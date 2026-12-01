package rw.school.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClassRequest {

    @NotBlank
    private String name;

    private String level;

    @NotNull
    private Integer academicYearId;

    private Integer classTeacherId;   // optional
}