package rw.school.sms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 20)
    private String method;            // CASH, BANK, MOBILE_MONEY

    @Column(length = 100)
    private String reference;         // bank slip or Mobile Money transaction ID

    @Column(name = "paid_on")
    private LocalDateTime paidOn;

    @ManyToOne
    @JoinColumn(name = "received_by")
    private User receivedBy;
}