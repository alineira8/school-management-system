package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.FeeStructure;

import java.util.List;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Integer> {

    List<FeeStructure> findBySchoolClassIdAndTermId(Integer classId, Integer termId);

    boolean existsBySchoolClassIdAndTermIdAndNameIgnoreCase(Integer classId, Integer termId, String name);
}