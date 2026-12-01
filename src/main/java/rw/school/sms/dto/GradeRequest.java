package rw.school.sms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class GradeRequest {

    @NotNull
    private Integer assessmentId;

    @NotEmpty
    @Valid
    private List<Item> records;

    @Getter
    @Setter
    public static class Item {

        @NotNull
        private Integer studentId;

        @NotNull
        @DecimalMin("0")
        private BigDecimal score;

        private String comment;
    }
}