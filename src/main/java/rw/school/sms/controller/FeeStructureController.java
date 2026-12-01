package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.FeeStructureRequest;
import rw.school.sms.entity.FeeStructure;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.entity.Term;
import rw.school.sms.repository.FeeStructureRepository;
import rw.school.sms.repository.SchoolClassRepository;
import rw.school.sms.repository.TermRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fee-structures")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")
public class FeeStructureController {

    private final FeeStructureRepository feeRepository;
    private final SchoolClassRepository classRepository;
    private final TermRepository termRepository;

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody FeeStructureRequest req) {

        SchoolClass schoolClass = classRepository.findById(req.getClassId()).orElse(null);
        if (schoolClass == null) {
            return error("Class not found");
        }

        Term term = termRepository.findById(req.getTermId()).orElse(null);
        if (term == null) {
            return error("Term not found");
        }

        if (!term.getAcademicYear().getId().equals(schoolClass.getAcademicYear().getId())) {
            return error("The term and the class must belong to the same academic year");
        }

        String name = req.getName().trim();
        if (feeRepository.existsBySchoolClassIdAndTermIdAndNameIgnoreCase(schoolClass.getId(), term.getId(), name)) {
            return error("This fee item already exists for this class and term");
        }

        FeeStructure fee = new FeeStructure();
        fee.setSchoolClass(schoolClass);
        fee.setTerm(term);
        fee.setName(name);
        fee.setAmount(req.getAmount());

        return ResponseEntity.status(HttpStatus.CREATED).body(feeRepository.save(fee));
    }

    @GetMapping
    public List<FeeStructure> list(@RequestParam Integer classId, @RequestParam Integer termId) {
        return feeRepository.findBySchoolClassIdAndTermId(classId, termId);
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}