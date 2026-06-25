package com.example.loan.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateLoanRequest {
    private BigDecimal amount;
    private Integer termMonths;
    private BigDecimal interestRate;
    private LocalDate startDate;
}
