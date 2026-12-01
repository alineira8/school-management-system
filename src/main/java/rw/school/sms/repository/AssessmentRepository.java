package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Assessment;

import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Integer> {

    List<Assessment> findByClassSubjectId(Integer classSubjectId);
}