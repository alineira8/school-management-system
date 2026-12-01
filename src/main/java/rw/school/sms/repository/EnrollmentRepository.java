package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Enrollment;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Integer> {

    boolean existsByStudentIdAndAcademicYearId(Integer studentId, Integer academicYearId);

    boolean existsByStudentIdAndSchoolClassId(Integer studentId, Integer classId);

    List<Enrollment> findBySchoolClassId(Integer classId);

    List<Enrollment> findByStudentId(Integer studentId);

    Optional<Enrollment> findByStudentIdAndAcademicYearId(Integer studentId, Integer academicYearId);
}