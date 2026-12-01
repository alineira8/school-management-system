package rw.school.sms.repository;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Announcement;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Integer> {

    List<Announcement> findAllByOrderByPostedAtDesc();

    List<Announcement> findByPostedByIdAndPostedAtAfter(Integer userId, LocalDateTime since);

}

