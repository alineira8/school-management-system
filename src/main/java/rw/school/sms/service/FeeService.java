package rw.school.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import rw.school.sms.entity.Invoice;
import rw.school.sms.entity.Payment;
import rw.school.sms.repository.PaymentRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FeeService {

    private final PaymentRepository paymentRepository;

    public BigDecimal paid(Invoice invoice) {
        return paymentRepository.findByInvoiceId(invoice.getId()).stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal balance(Invoice invoice) {
        return invoice.getTotalAmount().subtract(paid(invoice));
    }

    public String statusFor(Invoice invoice, BigDecimal paid) {
        if (paid.signum() <= 0) return "UNPAID";
        if (paid.compareTo(invoice.getTotalAmount()) >= 0) return "PAID";
        return "PARTIAL";
    }

    public Map<String, Object> summary(Invoice invoice) {
        BigDecimal paid = paid(invoice);
        BigDecimal balance = invoice.getTotalAmount().subtract(paid);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("invoiceId", invoice.getId());
        m.put("studentId", invoice.getStudent().getId());
        m.put("studentName", invoice.getStudent().getFirstName() + " " + invoice.getStudent().getLastName());
        m.put("term", invoice.getTerm().getName());
        m.put("totalAmount", invoice.getTotalAmount());
        m.put("paid", paid);
        m.put("balance", balance);
        m.put("status", invoice.getStatus());
        m.put("dueDate", invoice.getDueDate());
        m.put("overdue", balance.signum() > 0
                && invoice.getDueDate() != null
                && invoice.getDueDate().isBefore(LocalDate.now()));
        return m;
    }

    public Map<String, Object> receipt(Payment payment) {
        Invoice invoice = payment.getInvoice();

        // total paid on this invoice up to and including this payment
        BigDecimal paidUpToThis = paymentRepository.findByInvoiceId(invoice.getId()).stream()
                .filter(p -> p.getId() <= payment.getId())
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("receiptNo", String.format("RCPT-%06d", payment.getId()));
        m.put("paymentId", payment.getId());
        m.put("paidOn", payment.getPaidOn());
        m.put("studentName", invoice.getStudent().getFirstName() + " " + invoice.getStudent().getLastName());
        m.put("admissionNo", invoice.getStudent().getAdmissionNo());
        m.put("term", invoice.getTerm().getName());
        m.put("invoiceId", invoice.getId());
        m.put("invoiceTotal", invoice.getTotalAmount());
        m.put("amountPaid", payment.getAmount());
        m.put("totalPaidSoFar", paidUpToThis);
        m.put("balanceAfter", invoice.getTotalAmount().subtract(paidUpToThis));
        m.put("method", payment.getMethod());
        m.put("reference", payment.getReference());
        m.put("receivedBy", payment.getReceivedBy() != null ? payment.getReceivedBy().getFullName() : null);
        return m;
    }
}