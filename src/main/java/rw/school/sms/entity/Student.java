package rw.school.sms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "user_id")
    private User user;            // login account (optional for now)

    @Column(name = "admission_no", nullable = false, unique = true, length = 30)
    private String admissionNo;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(length = 10)
    private String gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    private String address;

    private String status = "ACTIVE";   // ACTIVE, GRADUATED, TRANSFERRED, SUSPENDED

    @Column(name = "admitted_on", insertable = false, updatable = false)
    private LocalDate admittedOn;
}