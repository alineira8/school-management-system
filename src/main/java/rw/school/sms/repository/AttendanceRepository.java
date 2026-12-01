package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Attendance;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Integer> {

    boolean existsByStudentIdAndAttendanceDate(Integer studentId, LocalDate date);

    List<Attendance> findBySchoolClassIdAndAttendanceDate(Integer classId, LocalDate date);

    List<Attendance> findByStudentId(Integer studentId);
}