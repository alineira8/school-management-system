package rw.school.sms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ParentRequest {

    @NotBlank
    private String fullName;

    private String phone;
    private String email;
    private String occupation;
}