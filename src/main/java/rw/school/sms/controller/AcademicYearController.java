package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.AcademicYearRequest;
import rw.school.sms.entity.AcademicYear;
import rw.school.sms.repository.AcademicYearRepository;

import java.util.List;

@RestController
@RequestMapping("/api/academic-years")
@RequiredArgsConstructor
public class AcademicYearController {

    private final AcademicYearRepository yearRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AcademicYear> create(@Valid @RequestBody AcademicYearRequest req) {

        // only one year can be the current one
        if (Boolean.TRUE.equals(req.getCurrent())) {
            yearRepository.findAll().forEach(y -> {
                y.setCurrent(false);
                yearRepository.save(y);
            });
        }

        AcademicYear year = new AcademicYear();
        year.setName(req.getName());
        year.setStartDate(req.getStartDate());
        year.setEndDate(req.getEndDate());
        year.setCurrent(Boolean.TRUE.equals(req.getCurrent()));

        return ResponseEntity.status(HttpStatus.CREATED).body(yearRepository.save(year));
    }

    @GetMapping
    public List<AcademicYear> all() {
        return yearRepository.findAll();
    }
}