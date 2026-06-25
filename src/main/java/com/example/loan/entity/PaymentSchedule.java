package com.example.loan.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payment_schedule")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "payment_number", nullable = false)
    private Integer paymentNumber;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    // Что нужно заплатить по плану
    @Column(name = "required_principal", nullable = false)
    private BigDecimal requiredPrincipal;

    @Column(name = "required_interest", nullable = false)
    private BigDecimal requiredInterest;

    @Column(name = "required_payment", nullable = false)
    private BigDecimal requiredPayment;

    // Что фактически заплачено
    @Column(name = "paid_principal")
    @Builder.Default
    private BigDecimal paidPrincipal = BigDecimal.ZERO;

    @Column(name = "paid_interest")
    @Builder.Default
    private BigDecimal paidInterest = BigDecimal.ZERO;

    @Column(name = "paid_payment")
    @Builder.Default
    private BigDecimal paidPayment = BigDecimal.ZERO;

    // Просрочка
    @Column(name = "overdue_principal")
    @Builder.Default
    private BigDecimal overduePrincipal = BigDecimal.ZERO;

    @Column(name = "overdue_interest")
    @Builder.Default
    private BigDecimal overdueInterest = BigDecimal.ZERO;

    @Column(name = "is_paid", nullable = false)
    @Builder.Default
    private Boolean isPaid = false;
}
