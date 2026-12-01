package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.EnrollmentRequest;
import rw.school.sms.entity.AcademicYear;
import rw.school.sms.entity.Enrollment;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.entity.Student;
import rw.school.sms.repository.EnrollmentRepository;
import rw.school.sms.repository.SchoolClassRepository;
import rw.school.sms.repository.StudentRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository classRepository;

    @PostMapping("/enrollments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> enroll(@Valid @RequestBody EnrollmentRequest req) {

        Student student = studentRepository.findById(req.getStudentId()).orElse(null);
        if (student == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Student not found"));
        }

        SchoolClass schoolClass = classRepository.findById(req.getClassId()).orElse(null);
        if (schoolClass == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Class not found"));
        }

        AcademicYear year = schoolClass.getAcademicYear();

        if (enrollmentRepository.existsByStudentIdAndAcademicYearId(student.getId(), year.getId())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Student is already enrolled in a class for this academic year"));
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSchoolClass(schoolClass);
        enrollment.setAcademicYear(year);

        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentRepository.save(enrollment));
    }

    @GetMapping("/classes/{classId}/students")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Student> studentsInClass(@PathVariable Integer classId) {
        return enrollmentRepository.findBySchoolClassId(classId)
                .stream()
                .map(Enrollment::getStudent)
                .toList();
    }
}