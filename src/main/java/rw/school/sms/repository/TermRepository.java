package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Term;

import java.util.List;

public interface TermRepository extends JpaRepository<Term, Integer> {
    List<Term> findByAcademicYearId(Integer academicYearId);
}