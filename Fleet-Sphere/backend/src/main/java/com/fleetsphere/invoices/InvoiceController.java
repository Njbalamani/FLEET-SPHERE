package com.fleetsphere.invoices;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.invoices.dto.InvoiceRequest;
import com.fleetsphere.invoices.dto.InvoiceResponse;
import com.fleetsphere.invoices.dto.PaymentRequest;
import com.fleetsphere.invoices.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/invoices")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_OFFICER','FLEET_MANAGER')")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<InvoiceResponse> list(@RequestParam(required = false) InvoiceStatus status, Pageable pageable) {
        return service.list(pageable, status);
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    public InvoiceResponse generate(@Valid @RequestBody InvoiceRequest request) {
        return service.generate(request);
    }

    @PostMapping("/{id}/payments")
    public PaymentResponse payment(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request) {
        return service.recordPayment(id, request);
    }

    @GetMapping("/{id}/payments")
    public List<PaymentResponse> payments(@PathVariable UUID id) {
        return service.payments(id);
    }
}
