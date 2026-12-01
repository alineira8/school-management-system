package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.ChangePasswordRequest;
import rw.school.sms.entity.Student;
import rw.school.sms.entity.User;
import rw.school.sms.repository.EnrollmentRepository;
import rw.school.sms.repository.StudentRepository;
import rw.school.sms.repository.UserRepository;
import rw.school.sms.service.AccessService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AccessService accessService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public ResponseEntity<?> me(Authentication auth) {

        User user = userRepository.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Account not found"));
        }

        // student: themselves. parent: their children. others: empty list.
        List<Map<String, Object>> students = new ArrayList<>();
        for (Integer id : accessService.studentIdsOf(auth)) {
            Student s = studentRepository.findById(id).orElse(null);
            if (s == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentId", s.getId());
            m.put("admissionNo", s.getAdmissionNo());
            m.put("name", s.getFirstName() + " " + s.getLastName());
            m.put("class", currentClassName(s.getId()));
            students.add(m);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", user.getId());
        body.put("fullName", user.getFullName());
        body.put("email", user.getEmail());
        body.put("phone", user.getPhone());
        body.put("role", user.getRole().getName());
        body.put("students", students);
        return ResponseEntity.ok(body);
    }

    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest req, Authentication auth) {

        User user = userRepository.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Account not found"));
        }

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Current password is incorrect"));
        }

        if (req.getCurrentPassword().equals(req.getNewPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "The new password must be different from the current one"));
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Password changed"));
    }

    private String currentClassName(Integer studentId) {
        return enrollmentRepository.findByStudentId(studentId).stream()
                .filter(e -> Boolean.TRUE.equals(e.getAcademicYear().getCurrent()))
                .map(e -> e.getSchoolClass().getName())
                .findFirst()
                .orElse(null);
    }
}