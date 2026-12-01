package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.PaymentRequest;
import rw.school.sms.entity.Invoice;
import rw.school.sms.entity.Payment;
import rw.school.sms.repository.InvoiceRepository;
import rw.school.sms.repository.PaymentRepository;
import rw.school.sms.repository.UserRepository;
import rw.school.sms.service.AccessService;
import rw.school.sms.service.FeeService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")
public class PaymentController {

    private static final Set<String> METHODS = Set.of("CASH", "BANK", "MOBILE_MONEY");

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final FeeService feeService;
    private final AccessService accessService;

    @PostMapping
    @Transactional
    public ResponseEntity<?> record(@Valid @RequestBody PaymentRequest req, Authentication auth) {

        Invoice invoice = invoiceRepository.findById(req.getInvoiceId()).orElse(null);
        if (invoice == null) {
            return error("Invoice not found");
        }

        String method = req.getMethod().toUpperCase();
        if (!METHODS.contains(method)) {
            return error("Invalid method. Use CASH, BANK or MOBILE_MONEY");
        }

        String reference = req.getReference() == null ? null : req.getReference().trim();
        if (reference != null && reference.isEmpty()) {
            reference = null;
        }

        if (!method.equals("CASH") && reference == null) {
            return error("A reference is required for BANK and MOBILE_MONEY payments");
        }

        if (reference != null && paymentRepository.existsByReference(reference)) {
            return error("This reference was already recorded");
        }

        BigDecimal balance = feeService.balance(invoice);
        if (balance.signum() <= 0) {
            return error("This invoice is already fully paid");
        }
        if (req.getAmount().compareTo(balance) > 0) {
            return error("Payment (" + req.getAmount() + ") is higher than the balance (" + balance + ")");
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(req.getAmount());
        payment.setMethod(method);
        payment.setReference(reference);
        payment.setPaidOn(LocalDateTime.now());
        payment.setReceivedBy(userRepository.findByEmail(auth.getName()).orElse(null));
        paymentRepository.save(payment);

        // update the invoice status: UNPAID -> PARTIAL -> PAID
        BigDecimal paid = feeService.paid(invoice);
        invoice.setStatus(feeService.statusFor(invoice, paid));
        invoiceRepository.save(invoice);

        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.receipt(payment));
    }

    // staff see any receipt; a student or parent only sees their own
    @GetMapping("/{id}/receipt")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','STUDENT','PARENT')")
    public ResponseEntity<?> receipt(@PathVariable Integer id, Authentication auth) {

        Payment payment = paymentRepository.findById(id).orElse(null);
        if (payment == null) {
            return error("Payment not found");
        }

        Integer studentId = payment.getInvoice().getStudent().getId();
        if (!accessService.canView(auth, studentId, Set.of("ADMIN", "ACCOUNTANT"))) {
            return accessService.denied();
        }

        return ResponseEntity.ok(feeService.receipt(payment));
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}