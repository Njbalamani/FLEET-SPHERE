package com.fleetsphere.vehicles;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.drivers.Driver;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.drivers.VerificationStatus;
import com.fleetsphere.files.SecureFileStorageService;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.users.Role;
import com.fleetsphere.vehicles.dto.VehicleAssignRequest;
import com.fleetsphere.vehicles.dto.VehicleAssignmentResponse;
import com.fleetsphere.vehicles.dto.VehicleDocumentResponse;
import com.fleetsphere.vehicles.dto.VehicleRequest;
import com.fleetsphere.vehicles.dto.VehicleResponse;
import com.fleetsphere.vehicles.dto.VehicleStatusRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class VehicleService {

    private final VehicleRepository repository;
    private final VehicleAssignmentRepository assignmentRepository;
    private final VehicleDocumentRepository documentRepository;
    private final DriverRepository driverRepository;
    private final SecureFileStorageService storageService;
    private final NotificationService notificationService;

    public VehicleService(VehicleRepository repository, VehicleAssignmentRepository assignmentRepository,
                          VehicleDocumentRepository documentRepository, DriverRepository driverRepository,
                          SecureFileStorageService storageService, NotificationService notificationService) {
        this.repository = repository;
        this.assignmentRepository = assignmentRepository;
        this.documentRepository = documentRepository;
        this.driverRepository = driverRepository;
        this.storageService = storageService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<VehicleResponse> list(Pageable pageable, VehicleStatus status,
                                               VehicleCategory category, String search) {
        Specification<Vehicle> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (category != null) predicates.add(cb.equal(root.get("category"), category));
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("vin")), value),
                        cb.like(cb.lower(root.get("registrationNumber")), value),
                        cb.like(cb.lower(root.get("make")), value),
                        cb.like(cb.lower(root.get("model")), value)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(VehicleService::toResponse));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "vehicles", key = "#id")
    public VehicleResponse get(UUID id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Vehicle findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));
    }

    @Audited(action = "VEHICLE_REGISTERED", entityType = "VEHICLE")
    @CacheEvict(value = "vehicles", allEntries = true)
    public VehicleResponse register(VehicleRequest request) {
        if (repository.existsByVinIgnoreCase(request.vin())) {
            throw new BusinessException("VIN already registered", HttpStatus.CONFLICT);
        }
        if (repository.existsByRegistrationNumberIgnoreCase(request.registrationNumber())) {
            throw new BusinessException("Registration number already registered", HttpStatus.CONFLICT);
        }
        Vehicle vehicle = new Vehicle();
        apply(vehicle, request);
        vehicle.status = VehicleStatus.AVAILABLE;
        vehicle.odometerKm = 0D;
        return toResponse(repository.save(vehicle));
    }

    @Audited(action = "VEHICLE_UPDATED", entityType = "VEHICLE")
    @CacheEvict(value = "vehicles", allEntries = true)
    public VehicleResponse update(UUID id, VehicleRequest request) {
        Vehicle vehicle = findEntity(id);
        if (repository.existsByVinIgnoreCase(request.vin()) &&
                !repository.findByVinIgnoreCase(request.vin()).orElseThrow().getId().equals(id)) {
            throw new BusinessException("VIN already registered", HttpStatus.CONFLICT);
        }
        if (repository.existsByRegistrationNumberIgnoreCase(request.registrationNumber()) &&
                !repository.findByRegistrationNumberIgnoreCase(request.registrationNumber()).orElseThrow().getId().equals(id)) {
            throw new BusinessException("Registration number already registered", HttpStatus.CONFLICT);
        }
        apply(vehicle, request);
        return toResponse(repository.save(vehicle));
    }

    @Audited(action = "VEHICLE_STATUS_CHANGED", entityType = "VEHICLE")
    @CacheEvict(value = "vehicles", allEntries = true)
    public VehicleResponse changeStatus(UUID id, VehicleStatusRequest request) {
        Vehicle vehicle = findEntity(id);
        if (request.status() == VehicleStatus.ASSIGNED && assignmentRepository.findByVehicleIdAndActiveTrue(id).isEmpty()) {
            throw new BusinessException("An available driver must be assigned before setting status to ASSIGNED");
        }
        if (request.status() == VehicleStatus.AVAILABLE && assignmentRepository.findByVehicleIdAndActiveTrue(id).isPresent()) {
            throw new BusinessException("Release the active driver assignment before making the vehicle available");
        }
        vehicle.status = request.status();
        return toResponse(repository.save(vehicle));
    }

    @Audited(action = "VEHICLE_ASSIGNED", entityType = "VEHICLE")
    @CacheEvict(value = "vehicles", allEntries = true)
    public VehicleAssignmentResponse assign(UUID vehicleId, VehicleAssignRequest request) {
        Vehicle vehicle = findEntity(vehicleId);
        if (vehicle.status != VehicleStatus.AVAILABLE) {
            throw new BusinessException("Vehicle is not available: " + vehicle.status);
        }
        if (assignmentRepository.findByVehicleIdAndActiveTrue(vehicleId).isPresent()) {
            throw new BusinessException("Vehicle already has an active assignment");
        }
        Driver driver = driverRepository.findById(request.driverId())
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + request.driverId()));
        validateDriver(driver);
        if (!assignmentRepository.findByDriverIdAndActiveTrue(driver.getId()).isEmpty()) {
            throw new BusinessException("Driver already has an active vehicle assignment");
        }
        VehicleAssignment assignment = new VehicleAssignment();
        assignment.vehicle = vehicle;
        assignment.driver = driver;
        assignment.startAt = request.startAt() == null ? Instant.now() : request.startAt();
        assignment.notes = request.notes();
        vehicle.status = VehicleStatus.ASSIGNED;
        driver.available = false;
        repository.save(vehicle);
        driverRepository.save(driver);
        return toAssignmentResponse(assignmentRepository.save(assignment));
    }

    @Audited(action = "VEHICLE_RELEASED", entityType = "VEHICLE")
    @CacheEvict(value = "vehicles", allEntries = true)
    public void release(UUID vehicleId) {
        VehicleAssignment assignment = assignmentRepository.findByVehicleIdAndActiveTrue(vehicleId)
                .orElseThrow(() -> new BusinessException("No active assignment found for this vehicle"));
        assignment.active = false;
        assignment.endAt = Instant.now();
        assignmentRepository.save(assignment);
        Vehicle vehicle = assignment.vehicle;
        vehicle.status = VehicleStatus.AVAILABLE;
        repository.save(vehicle);
        Driver driver = assignment.driver;
        driver.available = true;
        driverRepository.save(driver);
    }

    @Transactional(readOnly = true)
    public List<VehicleAssignmentResponse> assignments(UUID vehicleId) {
        return assignmentRepository.findByVehicleId(vehicleId).stream().map(VehicleService::toAssignmentResponse).toList();
    }

    @Audited(action = "VEHICLE_DOCUMENT_UPLOADED", entityType = "VEHICLE_DOCUMENT")
    public VehicleDocumentResponse addDocument(UUID vehicleId, VehicleDocument.DocumentType type,
                                               String documentNumber, Instant issueDate, Instant expiryDate,
                                               MultipartFile file) {
        Vehicle vehicle = findEntity(vehicleId);
        String storedName = storageService.store(file, "vehicle");
        VehicleDocument document = new VehicleDocument();
        document.vehicle = vehicle;
        document.documentType = type;
        document.documentNumber = documentNumber;
        document.issueDate = issueDate;
        document.expiryDate = expiryDate;
        document.originalName = file.getOriginalFilename();
        document.storedName = storedName;
        document.contentType = file.getContentType();
        document.uploadedBy = SecurityContextHolder.getContext().getAuthentication() == null
                ? "system" : SecurityContextHolder.getContext().getAuthentication().getName();
        return toDocumentResponse(documentRepository.save(document));
    }

    @Transactional(readOnly = true)
    public List<VehicleDocumentResponse> documents(UUID vehicleId) {
        return documentRepository.findByVehicleIdOrderByCreatedAtDesc(vehicleId).stream()
                .map(VehicleService::toDocumentResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentResource downloadDocument(UUID documentId) {
        VehicleDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + documentId));
        return new DocumentResource(storageService.load(document.storedName), document.originalName,
                document.contentType == null ? "application/octet-stream" : document.contentType);
    }

    @CacheEvict(value = "vehicles", allEntries = true)
    public void updateOdometer(UUID vehicleId, Double odometerKm) {
        Vehicle vehicle = findEntity(vehicleId);
        if (odometerKm != null && odometerKm > vehicle.odometerKm) {
            vehicle.odometerKm = odometerKm;
            repository.save(vehicle);
        }
    }

    @CacheEvict(value = "vehicles", allEntries = true)
    public void setStatus(UUID vehicleId, VehicleStatus status) {
        Vehicle vehicle = findEntity(vehicleId);
        vehicle.status = status;
        repository.save(vehicle);
    }

    private void validateDriver(Driver driver) {
        if (driver.status != DriverStatus.ACTIVE) throw new BusinessException("Driver is not active");
        if (!driver.available) throw new BusinessException("Driver is not available");
        if (driver.verificationStatus != VerificationStatus.VERIFIED) throw new BusinessException("Driver is not verified");
        if (driver.licenseExpiry.isBefore(LocalDate.now())) throw new BusinessException("Driver licence has expired");
    }

    private void apply(Vehicle vehicle, VehicleRequest request) {
        vehicle.vin = request.vin().trim().toUpperCase();
        vehicle.registrationNumber = request.registrationNumber().trim().toUpperCase();
        vehicle.make = request.make();
        vehicle.model = request.model();
        vehicle.modelYear = request.modelYear();
        vehicle.category = request.category();
        vehicle.registrationExpiry = request.registrationExpiry();
        vehicle.insuranceProvider = request.insuranceProvider();
        vehicle.insurancePolicyNumber = request.insurancePolicyNumber();
        vehicle.insuranceExpiry = request.insuranceExpiry();
        vehicle.color = request.color();
        vehicle.notes = request.notes();
    }

    public static VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.vin, vehicle.registrationNumber, vehicle.make,
                vehicle.model, vehicle.modelYear, vehicle.category, vehicle.status, vehicle.odometerKm,
                vehicle.registrationExpiry, vehicle.insuranceProvider, vehicle.insurancePolicyNumber,
                vehicle.insuranceExpiry, vehicle.color, vehicle.getCreatedAt());
    }

    private static VehicleAssignmentResponse toAssignmentResponse(VehicleAssignment assignment) {
        return new VehicleAssignmentResponse(assignment.getId(), assignment.vehicle.getId(),
                assignment.driver.getId(), assignment.driver.user.fullName, assignment.startAt,
                assignment.endAt, assignment.active, assignment.notes);
    }

    private static VehicleDocumentResponse toDocumentResponse(VehicleDocument document) {
        return new VehicleDocumentResponse(document.getId(), document.vehicle.getId(), document.documentType,
                document.documentNumber, document.issueDate, document.expiryDate, document.originalName,
                document.contentType, document.uploadedBy, document.getCreatedAt());
    }

    public record DocumentResource(Resource resource, String filename, String contentType) {
    }
}
