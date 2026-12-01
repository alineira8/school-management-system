package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.ClassSubject;

import java.util.List;

public interface ClassSubjectRepository extends JpaRepository<ClassSubject, Integer> {

    boolean existsBySchoolClassIdAndSubjectId(Integer classId, Integer subjectId);

    List<ClassSubject> findBySchoolClassId(Integer classId);

    List<ClassSubject> findByTeacherId(Integer teacherId);
}