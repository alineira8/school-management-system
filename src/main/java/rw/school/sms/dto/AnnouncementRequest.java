package rw.school.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class AnnouncementRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    private String body;

    @NotBlank
    private String audience;              // ALL, TEACHERS, STUDENTS, PARENTS, CLASS

    private Integer classId;              // required only when audience = CLASS

    private LocalDate expiresOn;          // optional
}