package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.TimetableSlot;

import java.util.List;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Integer> {

    List<TimetableSlot> findByDayOfWeek(Short dayOfWeek);

    List<TimetableSlot> findByClassSubject_SchoolClass_Id(Integer classId);

    List<TimetableSlot> findByClassSubject_Teacher_Id(Integer teacherId);
}