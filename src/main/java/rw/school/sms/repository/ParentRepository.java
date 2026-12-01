package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Parent;

import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Integer> {

    Optional<Parent> findByUserId(Integer userId);
}