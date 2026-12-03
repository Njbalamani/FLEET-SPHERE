package com.fleetsphere.maintenance;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "maintenance_parts")
public class MaintenancePart extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "maintenance_record_id", nullable = false)
    public MaintenanceRecord maintenanceRecord;

    @ManyToOne(optional = false)
    @JoinColumn(name = "spare_part_id", nullable = false)
    public SparePart sparePart;

    @Column(nullable = false)
    public Integer quantity = 1;

    @Column(name = "unit_cost", nullable = false)
    public Double unitCost = 0D;

    public MaintenancePart() {
    }
}
