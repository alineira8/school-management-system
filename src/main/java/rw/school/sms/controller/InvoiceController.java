package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.GenerateInvoicesRequest;
import rw.school.sms.entity.*;
import rw.school.sms.repository.*;
import rw.school.sms.service.AccessService;
import rw.school.sms.service.FeeService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")
public class InvoiceController {

    private final InvoiceRepository invoiceRepository;
    private final FeeStructureRepository feeRepository;
    private final SchoolClassRepository classRepository;
    private final TermRepository termRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final PaymentRepository paymentRepository;
    private final FeeService feeService;
    private final AccessService accessService;

    // one invoice per student of the class, from the class's fee items
    @PostMapping("/invoices/generate")
    @Transactional
    public ResponseEntity<?> generate(@Valid @RequestBody GenerateInvoicesRequest req) {

        SchoolClass schoolClass = classRepository.findById(req.getClassId()).orElse(null);
        if (schoolClass == null) {
            return error("Class not found");
        }

        Term term = termRepository.findById(req.getTermId()).orElse(null);
        if (term == null) {
            return error("Term not found");
        }

        if (!term.getAcademicYear().getId().equals(schoolClass.getAcademicYear().getId())) {
            return error("The term and the class must belong to the same academic year");
        }

        List<FeeStructure> fees = feeRepository.findBySchoolClassIdAndTermId(schoolClass.getId(), term.getId());
        if (fees.isEmpty()) {
            return error("No fee items defined for this class and term. Create them first");
        }

        List<Enrollment> enrollments = enrollmentRepository.findBySchoolClassId(schoolClass.getId());
        if (enrollments.isEmpty()) {
            return error("No students are enrolled in this class");
        }

        BigDecimal total = fees.stream()
                .map(FeeStructure::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Invoice> toSave = new ArrayList<>();
        int skipped = 0;

        for (Enrollment e : enrollments) {
            Student student = e.getStudent();

            if (invoiceRepository.existsByStudentIdAndTermId(student.getId(), term.getId())) {
                skipped++;
                continue;
            }

            Invoice invoice = new Invoice();
            invoice.setStudent(student);
            invoice.setTerm(term);
            invoice.setTotalAmount(total);
            invoice.setDueDate(req.getDueDate());
            invoice.setStatus("UNPAID");
            toSave.add(invoice);
        }

        invoiceRepository.saveAll(toSave);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("class", schoolClass.getName());
        body.put("term", term.getName());
        body.put("amountPerStudent", total);
        body.put("invoicesCreated", toSave.size());
        body.put("skippedAlreadyInvoiced", skipped);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    // staff see any invoice; a student or parent only sees their own
    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','STUDENT','PARENT')")
    public ResponseEntity<?> one(@PathVariable Integer id, Authentication auth) {

        Invoice invoice = invoiceRepository.findById(id).orElse(null);
        if (invoice == null) {
            return error("Invoice not found");
        }

        if (!accessService.canView(auth, invoice.getStudent().getId(), Set.of("ADMIN", "ACCOUNTANT"))) {
            return accessService.denied();
        }

        List<Map<String, Object>> payments = new ArrayList<>();
        for (Payment p : paymentRepository.findByInvoiceId(id)) {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("paymentId", p.getId());
            pm.put("amount", p.getAmount());
            pm.put("method", p.getMethod());
            pm.put("reference", p.getReference());
            pm.put("paidOn", p.getPaidOn());
            payments.add(pm);
        }

        Map<String, Object> body = new LinkedHashMap<>(feeService.summary(invoice));
        body.put("payments", payments);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/students/{studentId}/balance")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','STUDENT','PARENT')")
    public ResponseEntity<?> balance(@PathVariable Integer studentId, Authentication auth) {

        if (!accessService.canView(auth, studentId, Set.of("ADMIN", "ACCOUNTANT"))) {
            return accessService.denied();
        }

        Student student = studentRepository.findById(studentId).orElse(null);
        if (student == null) {
            return error("Student not found");
        }

        BigDecimal invoiced = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        List<Map<String, Object>> list = new ArrayList<>();

        for (Invoice invoice : invoiceRepository.findByStudentId(studentId)) {
            invoiced = invoiced.add(invoice.getTotalAmount());
            paid = paid.add(feeService.paid(invoice));
            list.add(feeService.summary(invoice));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentId", studentId);
        body.put("studentName", student.getFirstName() + " " + student.getLastName());
        body.put("totalInvoiced", invoiced);
        body.put("totalPaid", paid);
        body.put("totalBalance", invoiced.subtract(paid));
        body.put("invoices", list);
        return ResponseEntity.ok(body);
    }

    // unpaid or partly paid invoices, biggest balance first
    @GetMapping("/fees/defaulters")
    public Map<String, Object> defaulters(@RequestParam(required = false) Integer termId) {

        List<Map<String, Object>> list = new ArrayList<>();
        BigDecimal outstanding = BigDecimal.ZERO;

        for (Invoice invoice : invoiceRepository.findByStatusNot("PAID")) {
            if (termId != null && !invoice.getTerm().getId().equals(termId)) {
                continue;
            }
            BigDecimal balance = feeService.balance(invoice);
            if (balance.signum() <= 0) {
                continue;
            }
            outstanding = outstanding.add(balance);
            list.add(feeService.summary(invoice));
        }

        list.sort((a, b) -> ((BigDecimal) b.get("balance")).compareTo((BigDecimal) a.get("balance")));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("count", list.size());
        body.put("totalOutstanding", outstanding);
        body.put("invoices", list);
        return body;
    }

    // collected vs expected for one term
    @GetMapping("/fees/report")
    public ResponseEntity<?> report(@RequestParam Integer termId) {

        Term term = termRepository.findById(termId).orElse(null);
        if (term == null) {
            return error("Term not found");
        }

        BigDecimal expected = BigDecimal.ZERO;
        BigDecimal collected = BigDecimal.ZERO;
        int unpaid = 0, partial = 0, fullyPaid = 0;

        for (Invoice invoice : invoiceRepository.findByTermId(termId)) {
            expected = expected.add(invoice.getTotalAmount());
            collected = collected.add(feeService.paid(invoice));
            switch (invoice.getStatus()) {
                case "PAID" -> fullyPaid++;
                case "PARTIAL" -> partial++;
                default -> unpaid++;
            }
        }

        BigDecimal rate = expected.signum() == 0
                ? BigDecimal.ZERO
                : collected.multiply(BigDecimal.valueOf(100)).divide(expected, 1, RoundingMode.HALF_UP);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("term", term.getName());
        body.put("academicYear", term.getAcademicYear().getName());
        body.put("expected", expected);
        body.put("collected", collected);
        body.put("outstanding", expected.subtract(collected));
        body.put("collectionRatePercent", rate);
        body.put("invoicesUnpaid", unpaid);
        body.put("invoicesPartial", partial);
        body.put("invoicesPaid", fullyPaid);
        return ResponseEntity.ok(body);
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}