package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.LinkAccountRequest;
import rw.school.sms.entity.Parent;
import rw.school.sms.entity.Student;
import rw.school.sms.entity.User;
import rw.school.sms.repository.ParentRepository;
import rw.school.sms.repository.StudentRepository;
import rw.school.sms.repository.UserRepository;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AccountLinkController {

    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final UserRepository userRepository;

    @PutMapping("/students/{id}/account")
    public ResponseEntity<?> linkStudent(@PathVariable Integer id, @Valid @RequestBody LinkAccountRequest req) {

        Student student = studentRepository.findById(id).orElse(null);
        if (student == null) {
            return error("Student not found");
        }
        if (student.getUser() != null) {
            return error("This student already has a login account");
        }

        User user = userRepository.findById(req.getUserId()).orElse(null);
        if (user == null) {
            return error("User not found");
        }
        if (!"STUDENT".equals(user.getRole().getName())) {
            return error("The user must have the STUDENT role");
        }
        if (studentRepository.findByUserId(user.getId()).isPresent()) {
            return error("This user is already linked to another student");
        }

        student.setUser(user);
        studentRepository.save(student);

        return ResponseEntity.ok(Map.of(
                "studentId", student.getId(),
                "studentName", student.getFirstName() + " " + student.getLastName(),
                "account", user.getEmail()));
    }

    @PutMapping("/parents/{id}/account")
    public ResponseEntity<?> linkParent(@PathVariable Integer id, @Valid @RequestBody LinkAccountRequest req) {

        Parent parent = parentRepository.findById(id).orElse(null);
        if (parent == null) {
            return error("Parent not found");
        }
        if (parent.getUser() != null) {
            return error("This parent already has a login account");
        }

        User user = userRepository.findById(req.getUserId()).orElse(null);
        if (user == null) {
            return error("User not found");
        }
        if (!"PARENT".equals(user.getRole().getName())) {
            return error("The user must have the PARENT role");
        }
        if (parentRepository.findByUserId(user.getId()).isPresent()) {
            return error("This user is already linked to another parent");
        }

        parent.setUser(user);
        parentRepository.save(parent);

        return ResponseEntity.ok(Map.of(
                "parentId", parent.getId(),
                "parentName", parent.getFullName(),
                "account", user.getEmail()));
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}