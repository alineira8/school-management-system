package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.LinkParentRequest;
import rw.school.sms.dto.ParentRequest;
import rw.school.sms.entity.Parent;
import rw.school.sms.entity.Student;
import rw.school.sms.entity.StudentParent;
import rw.school.sms.entity.StudentParentId;
import rw.school.sms.repository.ParentRepository;
import rw.school.sms.repository.StudentParentRepository;
import rw.school.sms.repository.StudentRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ParentController {

    private final ParentRepository parentRepository;
    private final StudentRepository studentRepository;
    private final StudentParentRepository studentParentRepository;

    @PostMapping("/parents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Parent> create(@Valid @RequestBody ParentRequest req) {

        Parent parent = new Parent();
        parent.setFullName(req.getFullName());
        parent.setPhone(req.getPhone());
        parent.setEmail(req.getEmail());
        parent.setOccupation(req.getOccupation());

        return ResponseEntity.status(HttpStatus.CREATED).body(parentRepository.save(parent));
    }

    @GetMapping("/parents")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Parent> all() {
        return parentRepository.findAll();
    }

    @PostMapping("/student-parents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> link(@Valid @RequestBody LinkParentRequest req) {

        Student student = studentRepository.findById(req.getStudentId()).orElse(null);
        if (student == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Student not found"));
        }

        Parent parent = parentRepository.findById(req.getParentId()).orElse(null);
        if (parent == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Parent not found"));
        }

        StudentParentId key = new StudentParentId(student.getId(), parent.getId());
        if (studentParentRepository.existsById(key)) {
            return ResponseEntity.badRequest().body(Map.of("error", "This parent is already linked to this student"));
        }

        StudentParent link = new StudentParent();
        link.setId(key);
        link.setStudent(student);
        link.setParent(parent);
        link.setRelationship(req.getRelationship());

        return ResponseEntity.status(HttpStatus.CREATED).body(studentParentRepository.save(link));
    }

    @GetMapping("/students/{studentId}/parents")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Parent> parentsOfStudent(@PathVariable Integer studentId) {
        return studentParentRepository.findByStudentId(studentId)
                .stream()
                .map(StudentParent::getParent)
                .toList();
    }
}