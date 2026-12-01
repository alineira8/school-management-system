package rw.school.sms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class StudentRequest {

    @NotBlank
    private String admissionNo;

    @NotBlank
    private String firstName;

    @NotBlank
    private String lastName;

    private String gender;
    private LocalDate dateOfBirth;
    private String address;
}