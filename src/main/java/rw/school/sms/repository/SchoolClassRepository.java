package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.SchoolClass;

import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Integer> {

    List<SchoolClass> findByClassTeacherId(Integer teacherId);
}