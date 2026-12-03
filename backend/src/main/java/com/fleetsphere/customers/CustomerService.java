package com.fleetsphere.customers;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.customers.dto.CustomerRequest;
import com.fleetsphere.customers.dto.CustomerResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CustomerResponse> list(Pageable pageable) {
        return PagedResponse.from(repository.findAll(pageable).map(CustomerService::toResponse));
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        return toResponse(find(id));
    }

    public Customer find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }

    public CustomerResponse create(CustomerRequest request) {
        Customer customer = new Customer();
        apply(customer, request);
        return toResponse(repository.save(customer));
    }

    public CustomerResponse update(UUID id, CustomerRequest request) {
        Customer customer = find(id);
        apply(customer, request);
        return toResponse(repository.save(customer));
    }

    public void deactivate(UUID id) {
        Customer customer = find(id);
        customer.active = false;
        repository.save(customer);
    }

    private void apply(Customer customer, CustomerRequest request) {
        customer.name = request.name();
        customer.email = request.email();
        customer.phone = request.phone();
        customer.address = request.address();
        customer.company = request.company();
    }

    public static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.name, customer.email, customer.phone,
                customer.address, customer.company, customer.active, customer.getCreatedAt());
    }
}
