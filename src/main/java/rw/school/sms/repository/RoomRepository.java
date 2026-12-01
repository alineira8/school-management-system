package rw.school.sms.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rw.school.sms.entity.Room;

public interface RoomRepository extends JpaRepository<Room, Integer> {

    boolean existsByNameIgnoreCase(String name);
}