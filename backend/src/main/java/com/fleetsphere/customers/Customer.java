package com.fleetsphere.customers;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customer_email", columnList = "email")
})
public class Customer extends BaseEntity {

    @Column(nullable = false, length = 160)
    public String name;

    @Column(length = 160)
    public String email;

    @Column(length = 40)
    public String phone;

    @Column(length = 255)
    public String address;

    @Column(length = 160)
    public String company;

    @Column(nullable = false)
    public boolean active = true;

    public Customer() {
    }
}
