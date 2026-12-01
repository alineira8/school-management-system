package rw.school.sms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClassSubjectRequest {

    @NotNull
    private Integer classId;

    @NotNull
    private Integer subjectId;

    @NotNull
    private Integer teacherId;
}