package rw.school.sms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LinkParentRequest {

    @NotNull
    private Integer studentId;

    @NotNull
    private Integer parentId;

    private String relationship;   // Mother, Father, Guardian
}