package rw.school.sms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
public class TimetableRequest {

    @NotNull
    private Integer classSubjectId;

    private Integer roomId;               // optional

    @NotNull
    @Min(1)
    @Max(7)
    private Integer dayOfWeek;            // 1 = Monday ... 7 = Sunday

    @NotNull
    private LocalTime startTime;          // "08:00"

    @NotNull
    private LocalTime endTime;            // "09:00"
}