package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.ActiveRequest;
import rw.school.sms.dto.PasswordResetRequest;
import rw.school.sms.dto.UpdateUserRequest;
import rw.school.sms.entity.User;
import rw.school.sms.repository.UserRepository;

import java.util.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String role,
                                           @RequestParam(required = false) Boolean active) {
        return userRepository.findAll().stream()
                .filter(u -> role == null || u.getRole().getName().equalsIgnoreCase(role))
                .filter(u -> active == null || active.equals(!Boolean.FALSE.equals(u.getActive())))
                .sorted(Comparator.comparing(User::getId))
                .map(this::view)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> one(@PathVariable Integer id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return error("User not found");
        }
        return ResponseEntity.ok(view(user));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id,
                                    @Valid @RequestBody UpdateUserRequest req,
                                    Authentication auth) {

        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return error("User not found");
        }

        String email = req.getEmail().trim();

        // the email is the login name, so changing your own would end your session
        if (user.getEmail().equals(auth.getName()) && !user.getEmail().equals(email)) {
            return error("You cannot change your own email here, because it is your login name");
        }

        if (userRepository.existsByEmailAndIdNot(email, id)) {
            return error("Email already registered");
        }

        user.setFullName(req.getFullName().trim());
        user.setEmail(email);
        user.setPhone(req.getPhone());

        return ResponseEntity.ok(view(userRepository.save(user)));
    }

    // deactivate or reactivate an account
    @PutMapping("/{id}/active")
    public ResponseEntity<?> setActive(@PathVariable Integer id,
                                       @Valid @RequestBody ActiveRequest req,
                                       Authentication auth) {

        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return error("User not found");
        }

        if (!req.getActive() && user.getEmail().equals(auth.getName())) {
            return error("You cannot deactivate your own account");
        }

        user.setActive(req.getActive());
        return ResponseEntity.ok(view(userRepository.save(user)));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<?> resetPassword(@PathVariable Integer id,
                                           @Valid @RequestBody PasswordResetRequest req) {

        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return error("User not found");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Password reset for " + user.getEmail()));
    }

    private Map<String, Object> view(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone());
        m.put("role", u.getRole().getName());
        m.put("active", !Boolean.FALSE.equals(u.getActive()));
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}