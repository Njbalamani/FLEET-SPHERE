package com.fleetsphere.vehicles;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.vehicles.dto.VehicleAssignRequest;
import com.fleetsphere.vehicles.dto.VehicleAssignmentResponse;
import com.fleetsphere.vehicles.dto.VehicleDocumentResponse;
import com.fleetsphere.vehicles.dto.VehicleRequest;
import com.fleetsphere.vehicles.dto.VehicleResponse;
import com.fleetsphere.vehicles.dto.VehicleStatusRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/vehicles")
@PreAuthorize("isAuthenticated()")
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<VehicleResponse> list(
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return service.list(pageable, status, category, search);
    }

    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER')")
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        return service.register(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER')")
    public VehicleResponse update(@PathVariable UUID id, @Valid @RequestBody VehicleRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','MAINTENANCE_ENGINEER')")
    public VehicleResponse status(@PathVariable UUID id, @Valid @RequestBody VehicleStatusRequest request) {
        return service.changeStatus(id, request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public VehicleAssignmentResponse assign(@PathVariable UUID id, @Valid @RequestBody VehicleAssignRequest request) {
        return service.assign(id, request);
    }

    @PostMapping("/{id}/release")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public void release(@PathVariable UUID id) {
        service.release(id);
    }

    @GetMapping("/{id}/assignments")
    public List<VehicleAssignmentResponse> assignments(@PathVariable UUID id) {
        return service.assignments(id);
    }

    @GetMapping("/{id}/documents")
    public List<VehicleDocumentResponse> documents(@PathVariable UUID id) {
        return service.documents(id);
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public VehicleDocumentResponse uploadDocument(
            @PathVariable UUID id,
            @RequestParam VehicleDocument.DocumentType documentType,
            @RequestParam(required = false) String documentNumber,
            @RequestParam(required = false) Instant issueDate,
            @RequestParam(required = false) Instant expiryDate,
            @RequestParam("file") MultipartFile file) {
        return service.addDocument(id, documentType, documentNumber, issueDate, expiryDate, file);
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID documentId) {
        VehicleService.DocumentResource document = service.downloadDocument(documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.filename() + "\"")
                .body(document.resource());
    }
}
