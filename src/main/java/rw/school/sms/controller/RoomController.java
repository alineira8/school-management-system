package rw.school.sms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import rw.school.sms.dto.RoomRequest;
import rw.school.sms.entity.Room;
import rw.school.sms.repository.RoomRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomRepository roomRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody RoomRequest req) {

        String name = req.getName().trim();
        if (roomRepository.existsByNameIgnoreCase(name)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room name already exists"));
        }

        Room room = new Room();
        room.setName(name);
        room.setCapacity(req.getCapacity());

        return ResponseEntity.status(HttpStatus.CREATED).body(roomRepository.save(room));
    }

    @GetMapping
    public List<Room> all() {
        return roomRepository.findAll();
    }
}