package rw.school.sms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student_parents")
@Getter
@Setter
@NoArgsConstructor
public class StudentParent {

    @EmbeddedId
    private StudentParentId id = new StudentParentId();

    @ManyToOne
    @MapsId("studentId")
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne
    @MapsId("parentId")
    @JoinColumn(name = "parent_id")
    private Parent parent;

    @Column(length = 30)
    private String relationship;   // Mother, Father, Guardian
}