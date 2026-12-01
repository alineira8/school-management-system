package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.AnnouncementRequest;
import rw.school.sms.entity.Announcement;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.repository.AnnouncementRepository;
import rw.school.sms.repository.SchoolClassRepository;
import rw.school.sms.repository.UserRepository;
import rw.school.sms.service.AccessService;

import rw.school.sms.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private static final Set<String> AUDIENCES = Set.of("ALL", "TEACHERS", "STUDENTS", "PARENTS", "CLASS");

    private final AnnouncementRepository announcementRepository;
    private final SchoolClassRepository classRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

        @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<?> post(@Valid @RequestBody AnnouncementRequest req, Authentication auth) {

        String audience = req.getAudience().trim().toUpperCase();
        if (!AUDIENCES.contains(audience)) {
            return error("Invalid audience. Use ALL, TEACHERS, STUDENTS, PARENTS or CLASS");
        }

        if (req.getExpiresOn() != null && req.getExpiresOn().isBefore(LocalDate.now())) {
            return error("Expiry date cannot be in the past");
        }

        SchoolClass schoolClass = null;
        if (audience.equals("CLASS")) {
            if (req.getClassId() == null) {
                return error("classId is required when the audience is CLASS");
            }
            schoolClass = classRepository.findById(req.getClassId()).orElse(null);
            if (schoolClass == null) {
                return error("Class not found");
            }
        } else if (req.getClassId() != null) {
            return error("classId is only used when the audience is CLASS");
        }

        // admin can post to anyone; a teacher only to a class they teach
        if (!accessService.roleOf(auth).equals("ADMIN")) {
            if (!audience.equals("CLASS") || !accessService.classIdsOf(auth).contains(schoolClass.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Teachers can only post to classes they teach"));
            }
        }

        String title = req.getTitle().trim();
        String body = req.getBody().trim();
        User author = userRepository.findByEmail(auth.getName()).orElseThrow();

        // block an identical announcement from the same person within 10 minutes
        Integer classIdNow = schoolClass != null ? schoolClass.getId() : null;
        boolean duplicate = announcementRepository
                .findByPostedByIdAndPostedAtAfter(author.getId(), LocalDateTime.now().minusMinutes(10))
                .stream()
                .anyMatch(x -> x.getTitle().equalsIgnoreCase(title)
                        && x.getBody().equals(body)
                        && x.getAudience().equals(audience)
                        && Objects.equals(
                                x.getSchoolClass() != null ? x.getSchoolClass().getId() : null,
                                classIdNow));
        if (duplicate) {
            return error("You already posted this announcement in the last 10 minutes");
        }

        Announcement a = new Announcement();
        a.setTitle(title);
        a.setBody(body);
        a.setAudience(audience);
        a.setSchoolClass(schoolClass);
        a.setPostedBy(author);
        a.setPostedAt(LocalDateTime.now());
        a.setExpiresOn(req.getExpiresOn());

        return ResponseEntity.status(HttpStatus.CREATED).body(view(announcementRepository.save(a)));
    }
    // each user only sees what is meant for them, and expired ones are hidden
    @GetMapping
    public List<Map<String, Object>> mine(Authentication auth) {

        String role = accessService.roleOf(auth);
        Set<Integer> myClasses = accessService.classIdsOf(auth);
        LocalDate today = LocalDate.now();

        return announcementRepository.findAllByOrderByPostedAtDesc().stream()
                .filter(a -> a.getExpiresOn() == null || !a.getExpiresOn().isBefore(today))
                .filter(a -> visible(a, role, myClasses))
                .map(this::view)
                .toList();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<?> delete(@PathVariable Integer id, Authentication auth) {

        Announcement a = announcementRepository.findById(id).orElse(null);
        if (a == null) {
            return error("Announcement not found");
        }

        boolean admin = accessService.roleOf(auth).equals("ADMIN");
        boolean author = a.getPostedBy().getEmail().equals(auth.getName());
        if (!admin && !author) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You can only delete your own announcements"));
        }

        announcementRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Announcement deleted"));
    }

    private boolean visible(Announcement a, String role, Set<Integer> myClasses) {
        if (role.equals("ADMIN")) {
            return true;
        }
        return switch (a.getAudience()) {
            case "ALL" -> true;
            case "TEACHERS" -> role.equals("TEACHER");
            case "STUDENTS" -> role.equals("STUDENT");
            case "PARENTS" -> role.equals("PARENT");
            case "CLASS" -> a.getSchoolClass() != null && myClasses.contains(a.getSchoolClass().getId());
            default -> false;
        };
    }

    private Map<String, Object> view(Announcement a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("body", a.getBody());
        m.put("audience", a.getAudience());
        m.put("class", a.getSchoolClass() != null ? a.getSchoolClass().getName() : null);
        m.put("postedBy", a.getPostedBy().getFullName());
        m.put("postedAt", a.getPostedAt());
        m.put("expiresOn", a.getExpiresOn());
        return m;
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}