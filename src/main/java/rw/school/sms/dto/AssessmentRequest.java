package rw.school.sms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class AssessmentRequest {

    @NotNull
    private Integer classSubjectId;

    @NotNull
    private Integer termId;

    @NotBlank
    private String title;

    @NotBlank
    private String type;              // QUIZ, ASSIGNMENT, EXAM

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal maxScore;

    @DecimalMin("0.01")
    private BigDecimal weight;        // optional, default 100

    private LocalDate date;
}
