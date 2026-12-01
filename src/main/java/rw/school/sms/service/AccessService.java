package rw.school.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import rw.school.sms.entity.Enrollment;
import rw.school.sms.entity.User;
import rw.school.sms.repository.*;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class AccessService {

    private final UserRepository userRepository;
    private final SchoolClassRepository classRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final StudentParentRepository studentParentRepository;
    private final EnrollmentRepository enrollmentRepository;

    // ADMIN, TEACHER, STUDENT, PARENT or ACCOUNTANT
    public String roleOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse("");
    }

    public Set<Integer> classIdsOf(Authentication auth) {
        Set<Integer> ids = new HashSet<>();

        User user = userRepository.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ids;
        }

        switch (roleOf(auth)) {
            case "TEACHER" -> {
                classRepository.findByClassTeacherId(user.getId())
                        .forEach(c -> ids.add(c.getId()));
                classSubjectRepository.findByTeacherId(user.getId())
                        .forEach(cs -> ids.add(cs.getSchoolClass().getId()));
            }
            case "STUDENT" -> studentRepository.findByUserId(user.getId())
                    .ifPresent(s -> ids.addAll(currentClassIds(s.getId())));
            case "PARENT" -> parentRepository.findByUserId(user.getId())
                    .ifPresent(p -> studentParentRepository.findByParentId(p.getId())
                            .forEach(sp -> ids.addAll(currentClassIds(sp.getStudent().getId()))));
            default -> { }
        }

        return ids;
    }

    // student: themselves. parent: their children. everyone else: nobody.
    public Set<Integer> studentIdsOf(Authentication auth) {
        Set<Integer> ids = new TreeSet<>();

        User user = userRepository.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ids;
        }

        switch (roleOf(auth)) {
            case "STUDENT" -> studentRepository.findByUserId(user.getId())
                    .ifPresent(s -> ids.add(s.getId()));
            case "PARENT" -> parentRepository.findByUserId(user.getId())
                    .ifPresent(p -> studentParentRepository.findByParentId(p.getId())
                            .forEach(sp -> ids.add(sp.getStudent().getId())));
            default -> { }
        }

        return ids;
    }

    // staff roles (given by the caller) can view any student; students and parents only their own
    public boolean canView(Authentication auth, Integer studentId, Set<String> staffRoles) {
        if (staffRoles.contains(roleOf(auth))) {
            return true;
        }
        return studentIdsOf(auth).contains(studentId);
    }

    public ResponseEntity<Map<String, String>> denied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "You can only view your own records (or your children's)"));
    }

    // classes of a student in the current academic year
    private Set<Integer> currentClassIds(Integer studentId) {
        Set<Integer> ids = new HashSet<>();
        for (Enrollment e : enrollmentRepository.findByStudentId(studentId)) {
            if (Boolean.TRUE.equals(e.getAcademicYear().getCurrent())) {
                ids.add(e.getSchoolClass().getId());
            }
        }
        return ids;
    }
}