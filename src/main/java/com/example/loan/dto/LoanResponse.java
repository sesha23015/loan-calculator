package com.example.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class LoanResponse {
    private Long id;
    private BigDecimal amount;
    private Integer termMonths;
    private BigDecimal interestRate;
    private LocalDate startDate;
    private BigDecimal remainingPrincipal;
    private List<ScheduleEntryResponse> schedule;
    private List<OperationResponse> operations;
}
