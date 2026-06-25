package com.example.loan.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class MakePaymentRequest {
    private BigDecimal amount;
    private LocalDate paymentDate;
}
