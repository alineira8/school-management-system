package rw.school.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class TermRequest {

    @NotBlank
    private String name;

    @NotNull
    private Integer academicYearId;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;
}