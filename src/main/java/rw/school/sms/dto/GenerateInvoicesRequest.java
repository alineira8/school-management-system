package rw.school.sms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class GenerateInvoicesRequest {

    @NotNull
    private Integer classId;

    @NotNull
    private Integer termId;

    @NotNull
    private LocalDate dueDate;
}