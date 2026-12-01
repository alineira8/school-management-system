package rw.school.sms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EnrollmentRequest {

    @NotNull
    private Integer studentId;

    @NotNull
    private Integer classId;
}