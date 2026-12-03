package com.fleetsphere.vehicles;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "vehicle_documents", indexes = {
        @Index(name = "idx_vehicle_doc_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_vehicle_doc_expiry", columnList = "expiry_date")
})
public class VehicleDocument extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 40)
    public DocumentType documentType;

    @Column(name = "document_number", length = 80)
    public String documentNumber;

    @Column(name = "issue_date")
    public Instant issueDate;

    @Column(name = "expiry_date")
    public Instant expiryDate;

    @Column(name = "original_name", nullable = false, length = 255)
    public String originalName;

    @Column(name = "stored_name", nullable = false, unique = true, length = 255)
    public String storedName;

    @Column(name = "content_type", length = 120)
    public String contentType;

    @Column(name = "uploaded_by", length = 160)
    public String uploadedBy;

    public VehicleDocument() {
    }

    public enum DocumentType {
        REGISTRATION, INSURANCE, PERMIT, SERVICE_RECORD, OTHER
    }
}
