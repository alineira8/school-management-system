package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.ClassSubjectRequest;
import rw.school.sms.entity.ClassSubject;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.entity.Subject;
import rw.school.sms.entity.User;
import rw.school.sms.repository.ClassSubjectRepository;
import rw.school.sms.repository.SchoolClassRepository;
import rw.school.sms.repository.SubjectRepository;
import rw.school.sms.repository.UserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ClassSubjectController {

    private final ClassSubjectRepository classSubjectRepository;
    private final SchoolClassRepository classRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    @PostMapping("/class-subjects")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> assign(@Valid @RequestBody ClassSubjectRequest req) {

        SchoolClass schoolClass = classRepository.findById(req.getClassId()).orElse(null);
        if (schoolClass == null) {
            return error("Class not found");
        }

        Subject subject = subjectRepository.findById(req.getSubjectId()).orElse(null);
        if (subject == null) {
            return error("Subject not found");
        }

        User teacher = userRepository.findById(req.getTeacherId()).orElse(null);
        if (teacher == null || !"TEACHER".equals(teacher.getRole().getName())) {
            return error("Teacher must be an existing user with the TEACHER role");
        }

        if (classSubjectRepository.existsBySchoolClassIdAndSubjectId(schoolClass.getId(), subject.getId())) {
            return error("This subject is already assigned to this class");
        }

        ClassSubject cs = new ClassSubject();
        cs.setSchoolClass(schoolClass);
        cs.setSubject(subject);
        cs.setTeacher(teacher);

        return ResponseEntity.status(HttpStatus.CREATED).body(classSubjectRepository.save(cs));
    }

    @GetMapping("/classes/{classId}/subjects")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<ClassSubject> subjectsOfClass(@PathVariable Integer classId) {
        return classSubjectRepository.findBySchoolClassId(classId);
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}