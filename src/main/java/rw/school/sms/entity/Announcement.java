package rw.school.sms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "announcements")
@Getter
@Setter
@NoArgsConstructor
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private String body;

    @Column(length = 20)
    private String audience;              // ALL, TEACHERS, STUDENTS, PARENTS, CLASS

    @ManyToOne
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;      // only when audience = CLASS

    @ManyToOne(optional = false)
    @JoinColumn(name = "posted_by", nullable = false)
    private User postedBy;

    @Column(name = "posted_at")
    private LocalDateTime postedAt;

    @Column(name = "expires_on")
    private LocalDate expiresOn;
}