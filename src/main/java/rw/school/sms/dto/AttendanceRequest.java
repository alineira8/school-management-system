package rw.school.sms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class AttendanceRequest {

    @NotNull
    private Integer classId;

    @NotNull
    private LocalDate date;

    @NotEmpty
    @Valid
    private List<Item> records;

    @Getter
    @Setter
    public static class Item {

        @NotNull
        private Integer studentId;

        @NotBlank
        private String status;      // PRESENT, ABSENT, LATE, EXCUSED

        private String remarks;
    }
}