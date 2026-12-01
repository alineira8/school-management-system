package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.AttendanceRequest;
import rw.school.sms.entity.Attendance;
import rw.school.sms.entity.SchoolClass;
import rw.school.sms.entity.Student;
import rw.school.sms.entity.User;
import rw.school.sms.repository.*;
import rw.school.sms.service.AccessService;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendanceController {

    private static final Set<String> STATUSES = Set.of("PRESENT", "ABSENT", "LATE", "EXCUSED");

    private final AttendanceRepository attendanceRepository;
    private final SchoolClassRepository classRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @PostMapping("/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @Transactional
    public ResponseEntity<?> mark(@Valid @RequestBody AttendanceRequest req, Authentication auth) {

        if (req.getDate().isAfter(LocalDate.now())) {
            return error("Attendance cannot be marked for a future date");
        }

        SchoolClass schoolClass = classRepository.findById(req.getClassId()).orElse(null);
        if (schoolClass == null) {
            return error("Class not found");
        }

        User markedBy = userRepository.findByEmail(auth.getName()).orElse(null);

        List<Attendance> toSave = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();

        // check everything first, so nothing is saved if one record is wrong
        for (AttendanceRequest.Item item : req.getRecords()) {

            String status = item.getStatus().toUpperCase();
            if (!STATUSES.contains(status)) {
                return error("Invalid status '" + item.getStatus() + "'. Use PRESENT, ABSENT, LATE or EXCUSED");
            }

            if (!seen.add(item.getStudentId())) {
                return error("Student " + item.getStudentId() + " appears twice in the request");
            }

            Student student = studentRepository.findById(item.getStudentId()).orElse(null);
            if (student == null) {
                return error("Student not found: " + item.getStudentId());
            }

            if (!enrollmentRepository.existsByStudentIdAndSchoolClassId(student.getId(), schoolClass.getId())) {
                return error("Student " + student.getId() + " is not enrolled in this class");
            }

            if (attendanceRepository.existsByStudentIdAndAttendanceDate(student.getId(), req.getDate())) {
                return error("Attendance already marked for student " + student.getId() + " on " + req.getDate());
            }

            Attendance a = new Attendance();
            a.setStudent(student);
            a.setSchoolClass(schoolClass);
            a.setAttendanceDate(req.getDate());
            a.setStatus(status);
            a.setRemarks(item.getRemarks());
            a.setMarkedBy(markedBy);
            toSave.add(a);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceRepository.saveAll(toSave));
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Attendance> byClassAndDate(
            @RequestParam Integer classId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceRepository.findBySchoolClassIdAndAttendanceDate(classId, date);
    }

    @GetMapping("/students/{studentId}/attendance/summary")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT','PARENT')")
    public ResponseEntity<?> summary(@PathVariable Integer studentId, Authentication auth) {

        if (!accessService.canView(auth, studentId, Set.of("ADMIN", "TEACHER"))) {
            return accessService.denied();
        }

        Student student = studentRepository.findById(studentId).orElse(null);
        if (student == null) {
            return error("Student not found");
        }

        List<Attendance> records = attendanceRepository.findByStudentId(studentId);

        Map<String, Long> counts = new LinkedHashMap<>();
        for (String s : List.of("PRESENT", "ABSENT", "LATE", "EXCUSED")) {
            counts.put(s, records.stream().filter(r -> r.getStatus().equals(s)).count());
        }

        long total = records.size();
        long attended = counts.get("PRESENT") + counts.get("LATE");
        double rate = total == 0 ? 0 : Math.round(attended * 1000.0 / total) / 10.0;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentId", studentId);
        body.put("studentName", student.getFirstName() + " " + student.getLastName());
        body.put("totalDays", total);
        body.put("counts", counts);
        body.put("attendanceRatePercent", rate);   // (PRESENT + LATE) / total days
        return ResponseEntity.ok(body);
    }

    // day-by-day attendance of one student, newest first
    @GetMapping("/students/{studentId}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT','PARENT')")
    public ResponseEntity<?> history(@PathVariable Integer studentId, Authentication auth) {

        if (!accessService.canView(auth, studentId, Set.of("ADMIN", "TEACHER"))) {
            return accessService.denied();
        }

        if (!studentRepository.existsById(studentId)) {
            return error("Student not found");
        }

        List<Map<String, Object>> list = attendanceRepository.findByStudentId(studentId).stream()
                .sorted(Comparator.comparing(Attendance::getAttendanceDate).reversed())
                .map(this::attendanceView)
                .toList();

        return ResponseEntity.ok(list);
    }

    private Map<String, Object> attendanceView(Attendance a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("date", a.getAttendanceDate());
        m.put("status", a.getStatus());
        m.put("remarks", a.getRemarks());
        m.put("class", a.getSchoolClass().getName());
        return m;
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}