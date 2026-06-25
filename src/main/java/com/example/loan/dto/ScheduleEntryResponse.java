package com.example.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class ScheduleEntryResponse {
    private Integer paymentNumber;
    private LocalDate paymentDate;
    
    // Плановые суммы (что должно быть заплачено)
    private BigDecimal requiredPrincipal;
    private BigDecimal requiredInterest;
    private BigDecimal requiredPayment;
    
    // Фактически заплачено
    private BigDecimal paidPrincipal;
    private BigDecimal paidInterest;
    private BigDecimal paidPayment;
    
    // Просрочка
    private BigDecimal overduePrincipal;
    private BigDecimal overdueInterest;
    
    private Boolean isPaid;
}
