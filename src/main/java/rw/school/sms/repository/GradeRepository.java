package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Grade;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Integer> {

    List<Grade> findByAssessmentId(Integer assessmentId);

    Optional<Grade> findByAssessmentIdAndStudentId(Integer assessmentId, Integer studentId);

    List<Grade> findByAssessment_ClassSubject_SchoolClass_IdAndAssessment_Term_Id(Integer classId, Integer termId);
}