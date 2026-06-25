package com.example.loan.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payment_operations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "operation_date", nullable = false)
    private LocalDate operationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false)
    private OperationType operationType;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "principal_part", nullable = false)
    private BigDecimal principalPart;

    @Column(name = "interest_part", nullable = false)
    private BigDecimal interestPart;

    public enum OperationType {
        SCHEDULED,  // Плановый платеж
        EARLY       // Досрочное погашение
    }
}
