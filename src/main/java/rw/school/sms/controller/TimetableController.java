package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.TimetableRequest;
import rw.school.sms.entity.ClassSubject;
import rw.school.sms.entity.Room;
import rw.school.sms.entity.TimetableSlot;
import rw.school.sms.entity.User;
import rw.school.sms.repository.*;
import rw.school.sms.service.AccessService;

import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TimetableController {

    private static final String[] DAYS =
            {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    private static final Comparator<TimetableSlot> ORDER =
            Comparator.comparing(TimetableSlot::getDayOfWeek)
                    .thenComparing(TimetableSlot::getStartTime);

    private final TimetableSlotRepository timetableRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final RoomRepository roomRepository;
    private final SchoolClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @PostMapping("/timetable")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody TimetableRequest req) {

        ClassSubject cs = classSubjectRepository.findById(req.getClassSubjectId()).orElse(null);
        if (cs == null) {
            return error("Class subject not found");
        }

        Room room = null;
        if (req.getRoomId() != null) {
            room = roomRepository.findById(req.getRoomId()).orElse(null);
            if (room == null) {
                return error("Room not found");
            }
        }

        if (!req.getEndTime().isAfter(req.getStartTime())) {
            return error("End time must be after start time");
        }

        // the room must be big enough for the class
        if (room != null && room.getCapacity() != null) {
            int students = enrollmentRepository.findBySchoolClassId(cs.getSchoolClass().getId()).size();
            if (students > room.getCapacity()) {
                return error("Room " + room.getName() + " holds " + room.getCapacity()
                        + " but the class has " + students + " students");
            }
        }

        // clash detection: same class, same teacher or same room at overlapping times
        for (TimetableSlot other : timetableRepository.findByDayOfWeek(req.getDayOfWeek().shortValue())) {

            boolean overlap = req.getStartTime().isBefore(other.getEndTime())
                    && req.getEndTime().isAfter(other.getStartTime());
            if (!overlap) {
                continue;
            }

            ClassSubject o = other.getClassSubject();
            String when = " (" + other.getStartTime() + " to " + other.getEndTime() + ")";

            if (o.getSchoolClass().getId().equals(cs.getSchoolClass().getId())) {
                return error("Clash: " + cs.getSchoolClass().getName() + " already has "
                        + o.getSubject().getName() + when);
            }

            if (cs.getTeacher() != null && o.getTeacher() != null
                    && o.getTeacher().getId().equals(cs.getTeacher().getId())) {
                return error("Clash: " + cs.getTeacher().getFullName() + " is already teaching "
                        + o.getSubject().getName() + " to " + o.getSchoolClass().getName() + when);
            }

            if (room != null && other.getRoom() != null && other.getRoom().getId().equals(room.getId())) {
                return error("Clash: room " + room.getName() + " is already used by "
                        + o.getSchoolClass().getName() + " (" + o.getSubject().getName() + ")" + when);
            }
        }

        TimetableSlot slot = new TimetableSlot();
        slot.setClassSubject(cs);
        slot.setRoom(room);
        slot.setDayOfWeek(req.getDayOfWeek().shortValue());
        slot.setStartTime(req.getStartTime());
        slot.setEndTime(req.getEndTime());

        return ResponseEntity.status(HttpStatus.CREATED).body(view(timetableRepository.save(slot)));
    }

    @DeleteMapping("/timetable/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@PathVariable Integer id) {

        if (!timetableRepository.existsById(id)) {
            return error("Timetable slot not found");
        }
        timetableRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Timetable slot deleted"));
    }

    // timetable of one class, in day and time order
    @GetMapping("/timetable")
    public ResponseEntity<?> byClass(@RequestParam Integer classId) {

        if (!classRepository.existsById(classId)) {
            return error("Class not found");
        }

        return ResponseEntity.ok(timetableRepository.findByClassSubject_SchoolClass_Id(classId).stream()
                .sorted(ORDER)
                .map(this::view)
                .toList());
    }

    // teacher: own lessons. student: own class. parent: children's classes.
    @GetMapping("/timetable/me")
    public ResponseEntity<?> mine(Authentication auth) {

        String role = accessService.roleOf(auth);
        List<TimetableSlot> slots = new ArrayList<>();

        if (role.equals("TEACHER")) {
            User user = userRepository.findByEmail(auth.getName()).orElse(null);
            if (user != null) {
                slots.addAll(timetableRepository.findByClassSubject_Teacher_Id(user.getId()));
            }

        } else if (role.equals("STUDENT") || role.equals("PARENT")) {
            Set<Integer> classIds = accessService.classIdsOf(auth);
            if (classIds.isEmpty()) {
                return error("No class found for your account. Ask the admin to link your account to your student or parent record");
            }
            for (Integer classId : classIds) {
                slots.addAll(timetableRepository.findByClassSubject_SchoolClass_Id(classId));
            }

        } else {
            return error("This role has no personal timetable. Use GET /api/timetable?classId=");
        }

        return ResponseEntity.ok(slots.stream().sorted(ORDER).map(this::view).toList());
    }

    private Map<String, Object> view(TimetableSlot s) {
        ClassSubject cs = s.getClassSubject();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("day", DAYS[s.getDayOfWeek()]);
        m.put("dayOfWeek", s.getDayOfWeek());
        m.put("startTime", s.getStartTime());
        m.put("endTime", s.getEndTime());
        m.put("subject", cs.getSubject().getName());
        m.put("class", cs.getSchoolClass().getName());
        m.put("teacher", cs.getTeacher() != null ? cs.getTeacher().getFullName() : null);
        m.put("room", s.getRoom() != null ? s.getRoom().getName() : null);
        return m;
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}