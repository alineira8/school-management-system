package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.SubjectRequest;
import rw.school.sms.entity.Subject;
import rw.school.sms.repository.SubjectRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectRepository subjectRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody SubjectRequest req) {

        String code = req.getCode().trim().toUpperCase();

        if (subjectRepository.existsByCode(code)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Subject code already exists"));
        }

        Subject subject = new Subject();
        subject.setName(req.getName().trim());
        subject.setCode(code);

        return ResponseEntity.status(HttpStatus.CREATED).body(subjectRepository.save(subject));
    }

    @GetMapping
    public List<Subject> all() {
        return subjectRepository.findAll();
    }
}