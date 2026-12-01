package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.StudentRequest;
import rw.school.sms.entity.Student;
import rw.school.sms.repository.StudentRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentRepository studentRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody StudentRequest req) {

        if (studentRepository.existsByAdmissionNo(req.getAdmissionNo())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Admission number already exists"));
        }

        Student student = new Student();
        student.setAdmissionNo(req.getAdmissionNo());
        student.setFirstName(req.getFirstName());
        student.setLastName(req.getLastName());
        student.setGender(req.getGender());
        student.setDateOfBirth(req.getDateOfBirth());
        student.setAddress(req.getAddress());

        return ResponseEntity.status(HttpStatus.CREATED).body(studentRepository.save(student));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Student> all() {
        return studentRepository.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<Student> one(@PathVariable Integer id) {
        return ResponseEntity.of(studentRepository.findById(id));
    }
}