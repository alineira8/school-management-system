package rw.school.sms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "attendance")
@Getter
@Setter
@NoArgsConstructor
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private SchoolClass schoolClass;

    @Column(name = "date", nullable = false)
    private LocalDate attendanceDate;

    @Column(nullable = false, length = 10)
    private String status;        // PRESENT, ABSENT, LATE, EXCUSED

    private String remarks;

    @ManyToOne
    @JoinColumn(name = "marked_by")
    private User markedBy;
}