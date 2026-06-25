package com.example.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class OperationResponse {
    private Long id;
    private LocalDate operationDate;
    private String operationType;
    private BigDecimal amount;
    private BigDecimal principalPart;
    private BigDecimal interestPart;
}
