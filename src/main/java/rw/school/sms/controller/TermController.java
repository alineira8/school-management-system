package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.TermRequest;
import rw.school.sms.entity.AcademicYear;
import rw.school.sms.entity.Term;
import rw.school.sms.repository.AcademicYearRepository;
import rw.school.sms.repository.TermRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/terms")
@RequiredArgsConstructor
public class TermController {

    private final TermRepository termRepository;
    private final AcademicYearRepository yearRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody TermRequest req) {

        AcademicYear year = yearRepository.findById(req.getAcademicYearId()).orElse(null);
        if (year == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Academic year not found"));
        }

        if (!req.getEndDate().isAfter(req.getStartDate())) {
            return ResponseEntity.badRequest().body(Map.of("error", "End date must be after start date"));
        }

        if (req.getStartDate().isBefore(year.getStartDate()) || req.getEndDate().isAfter(year.getEndDate())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Term dates must be inside the academic year (" + year.getStartDate() + " to " + year.getEndDate() + ")"));
        }

        Term term = new Term();
        term.setAcademicYear(year);
        term.setName(req.getName());
        term.setStartDate(req.getStartDate());
        term.setEndDate(req.getEndDate());

        return ResponseEntity.status(HttpStatus.CREATED).body(termRepository.save(term));
    }

    @GetMapping
    public List<Term> byYear(@RequestParam Integer academicYearId) {
        return termRepository.findByAcademicYearId(academicYearId);
    }
}