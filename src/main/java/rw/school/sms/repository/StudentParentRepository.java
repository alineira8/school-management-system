package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.StudentParent;
import rw.school.sms.entity.StudentParentId;

import java.util.List;

public interface StudentParentRepository extends JpaRepository<StudentParent, StudentParentId> {

    List<StudentParent> findByStudentId(Integer studentId);

    List<StudentParent> findByParentId(Integer parentId);
}