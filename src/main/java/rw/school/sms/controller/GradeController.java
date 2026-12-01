package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.AssessmentRequest;
import rw.school.sms.dto.GradeRequest;
import rw.school.sms.entity.*;
import rw.school.sms.repository.*;
import rw.school.sms.service.AccessService;
import rw.school.sms.service.ReportCardService;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GradeController {

    private static final Set<String> TYPES = Set.of("QUIZ", "ASSIGNMENT", "EXAM");

    private final AssessmentRepository assessmentRepository;
    private final GradeRepository gradeRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TermRepository termRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final ReportCardService reportCardService;
    private final AccessService accessService;

    @PostMapping("/assessments")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<?> createAssessment(@Valid @RequestBody AssessmentRequest req, Authentication auth) {

        ClassSubject cs = classSubjectRepository.findById(req.getClassSubjectId()).orElse(null);
        if (cs == null) {
            return error("Class subject not found");
        }
        if (!canManage(cs, auth)) {
            return forbidden();
        }

        Term term = termRepository.findById(req.getTermId()).orElse(null);
        if (term == null) {
            return error("Term not found");
        }
        if (!term.getAcademicYear().getId().equals(cs.getSchoolClass().getAcademicYear().getId())) {
            return error("The term and the class must belong to the same academic year");
        }

        String type = req.getType().toUpperCase();
        if (!TYPES.contains(type)) {
            return error("Invalid type. Use QUIZ, ASSIGNMENT or EXAM");
        }

        Assessment a = new Assessment();
        a.setClassSubject(cs);
        a.setTerm(term);
        a.setTitle(req.getTitle());
        a.setType(type);
        a.setMaxScore(req.getMaxScore());
        a.setWeight(req.getWeight() != null ? req.getWeight() : new BigDecimal("100"));
        a.setAssessmentDate(req.getDate());

        return ResponseEntity.status(HttpStatus.CREATED).body(assessmentRepository.save(a));
    }

    @GetMapping("/assessments")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Assessment> assessments(@RequestParam Integer classSubjectId,
                                        @RequestParam(required = false) Integer termId) {
        return assessmentRepository.findByClassSubjectId(classSubjectId).stream()
                .filter(a -> termId == null || a.getTerm().getId().equals(termId))
                .toList();
    }

    @PostMapping("/grades")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @Transactional
    public ResponseEntity<?> enterGrades(@Valid @RequestBody GradeRequest req, Authentication auth) {

        Assessment assessment = assessmentRepository.findById(req.getAssessmentId()).orElse(null);
        if (assessment == null) {
            return error("Assessment not found");
        }

        ClassSubject cs = assessment.getClassSubject();
        if (!canManage(cs, auth)) {
            return forbidden();
        }

        User enteredBy = userRepository.findByEmail(auth.getName()).orElse(null);

        List<Grade> toSave = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();

        // check everything first, so nothing is saved if one record is wrong
        for (GradeRequest.Item item : req.getRecords()) {

            if (!seen.add(item.getStudentId())) {
                return error("Student " + item.getStudentId() + " appears twice in the request");
            }

            Student student = studentRepository.findById(item.getStudentId()).orElse(null);
            if (student == null) {
                return error("Student not found: " + item.getStudentId());
            }

            if (!enrollmentRepository.existsByStudentIdAndSchoolClassId(student.getId(), cs.getSchoolClass().getId())) {
                return error("Student " + student.getId() + " is not enrolled in this class");
            }

            if (item.getScore().compareTo(assessment.getMaxScore()) > 0) {
                return error("Score for student " + student.getId()
                        + " cannot be higher than the maximum (" + assessment.getMaxScore() + ")");
            }

            // new mark, or update the existing one
            Grade grade = gradeRepository
                    .findByAssessmentIdAndStudentId(assessment.getId(), student.getId())
                    .orElseGet(Grade::new);
            grade.setAssessment(assessment);
            grade.setStudent(student);
            grade.setScore(item.getScore());
            grade.setComment(item.getComment());
            grade.setEnteredBy(enteredBy);
            toSave.add(grade);
        }

        return ResponseEntity.ok(gradeRepository.saveAll(toSave));
    }

    @GetMapping("/assessments/{id}/grades")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<?> gradesOfAssessment(@PathVariable Integer id, Authentication auth) {

        Assessment assessment = assessmentRepository.findById(id).orElse(null);
        if (assessment == null) {
            return error("Assessment not found");
        }
        if (!canManage(assessment.getClassSubject(), auth)) {
            return forbidden();
        }
        return ResponseEntity.ok(gradeRepository.findByAssessmentId(id));
    }

    // staff see any report card; a student or parent only sees their own
    @GetMapping("/students/{studentId}/report-card")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT','PARENT')")
    public ResponseEntity<?> reportCard(@PathVariable Integer studentId,
                                        @RequestParam Integer termId,
                                        Authentication auth) {

        if (!accessService.canView(auth, studentId, Set.of("ADMIN", "TEACHER"))) {
            return accessService.denied();
        }

        try {
            return ResponseEntity.ok(reportCardService.build(studentId, termId));
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        }
    }

    // admin: any subject. teacher: only the subjects assigned to them
    private boolean canManage(ClassSubject cs, Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (admin) {
            return true;
        }
        return cs.getTeacher() != null && cs.getTeacher().getEmail().equals(auth.getName());
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    private ResponseEntity<Map<String, String>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "You are not the teacher of this subject"));
    }
}