package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.ClassRequest;
import rw.school.sms.entity.AcademicYear;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.entity.User;
import rw.school.sms.repository.AcademicYearRepository;
import rw.school.sms.repository.SchoolClassRepository;
import rw.school.sms.repository.UserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/classes")
@RequiredArgsConstructor
public class ClassController {

    private final SchoolClassRepository classRepository;
    private final AcademicYearRepository yearRepository;
    private final UserRepository userRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody ClassRequest req) {

        AcademicYear year = yearRepository.findById(req.getAcademicYearId()).orElse(null);
        if (year == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Academic year not found"));
        }

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setName(req.getName());
        schoolClass.setLevel(req.getLevel());
        schoolClass.setAcademicYear(year);

        if (req.getClassTeacherId() != null) {
            User teacher = userRepository.findById(req.getClassTeacherId()).orElse(null);
            if (teacher == null || !"TEACHER".equals(teacher.getRole().getName())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Class teacher must be an existing TEACHER user"));
            }
            schoolClass.setClassTeacher(teacher);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(classRepository.save(schoolClass));
    }

    @GetMapping
    public List<SchoolClass> all() {
        return classRepository.findAll();
    }
}