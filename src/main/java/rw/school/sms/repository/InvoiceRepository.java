package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Invoice;

import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Integer> {

    boolean existsByStudentIdAndTermId(Integer studentId, Integer termId);

    List<Invoice> findByStudentId(Integer studentId);

    List<Invoice> findByTermId(Integer termId);

    List<Invoice> findByStatusNot(String status);
}