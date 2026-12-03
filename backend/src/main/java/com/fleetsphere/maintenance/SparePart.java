package com.fleetsphere.maintenance;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "spare_parts", indexes = {
        @Index(name = "idx_spare_part_sku", columnList = "sku")
})
public class SparePart extends BaseEntity {

    @Column(nullable = false, unique = true, length = 60)
    public String sku;

    @Column(nullable = false, length = 160)
    public String name;

    @Column(name = "quantity_in_stock", nullable = false)
    public Integer quantityInStock = 0;

    @Column(name = "unit_cost", nullable = false)
    public Double unitCost = 0D;

    @Column(name = "reorder_level", nullable = false)
    public Integer reorderLevel = 0;

    public SparePart() {
    }
}
