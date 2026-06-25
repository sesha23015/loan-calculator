package com.example.loan.service;

import com.example.loan.entity.Loan;
import com.example.loan.entity.PaymentSchedule;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class LoanCalculationService {

    /**
     * Рассчитывает аннуитетный платеж
     */
    public BigDecimal calculateAnnuityPayment(BigDecimal principal, BigDecimal annualRate, int termMonths) {
        if (termMonths == 0) {
            return principal;
        }

        // Месячная процентная ставка
        BigDecimal monthlyRate = annualRate
                .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);

        // (1 + i)^n
        double monthlyRateDouble = monthlyRate.doubleValue();
        double power = Math.pow(1 + monthlyRateDouble, termMonths);

        // P = S * (i * (1 + i)^n) / ((1 + i)^n - 1)
        BigDecimal numerator = monthlyRate.multiply(BigDecimal.valueOf(power));
        BigDecimal denominator = BigDecimal.valueOf(power - 1);

        return principal.multiply(numerator)
                .divide(denominator, 2, RoundingMode.HALF_UP);
    }

    /**
     * Генерирует плановый график для кредита
     */
    public List<PaymentSchedule> generateSchedule(Loan loan) {
        List<PaymentSchedule> schedule = new ArrayList<>();
        
        BigDecimal remainingPrincipal = loan.getRemainingPrincipal();
        BigDecimal annualRate = loan.getInterestRate();
        int termMonths = loan.getTermMonths();
        LocalDate startDate = loan.getStartDate();

        // Рассчитываем аннуитетный платеж
        BigDecimal annuityPayment = calculateAnnuityPayment(remainingPrincipal, annualRate, termMonths);

        BigDecimal currentPrincipal = remainingPrincipal;
        int paymentNumber = 1;

        while (currentPrincipal.compareTo(BigDecimal.ZERO) > 0) {
            // Рассчитываем проценты за месяц
            BigDecimal monthlyRate = annualRate
                    .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP)
                    .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
            
            BigDecimal interest = currentPrincipal.multiply(monthlyRate)
                    .setScale(2, RoundingMode.HALF_UP);

            // Основная часть платежа
            BigDecimal principalPart = annuityPayment.subtract(interest);

            // Если последняя выплата больше остатка, корректируем
            if (principalPart.compareTo(currentPrincipal) > 0) {
                principalPart = currentPrincipal;
                interest = annuityPayment.subtract(principalPart);
                if (interest.compareTo(BigDecimal.ZERO) < 0) {
                    interest = BigDecimal.ZERO;
                }
            }

            // Дата платежа (каждый месяц)
            LocalDate paymentDate = startDate.plusMonths(paymentNumber);

            PaymentSchedule payment = PaymentSchedule.builder()
                    .loan(loan)
                    .paymentNumber(paymentNumber)
                    .paymentDate(paymentDate)
                    .requiredPrincipal(principalPart)
                    .requiredInterest(interest)
                    .requiredPayment(principalPart.add(interest))
                    .build();

            schedule.add(payment);

            // Уменьшаем остаток долга
            currentPrincipal = currentPrincipal.subtract(principalPart);
            
            // Если остаток очень маленький (меньше 1 рубля), добавляем к последнему платежу
            if (currentPrincipal.compareTo(BigDecimal.ZERO) > 0 && 
                currentPrincipal.compareTo(BigDecimal.ONE) < 0) {
                payment.setRequiredPrincipal(payment.getRequiredPrincipal().add(currentPrincipal));
                payment.setRequiredPayment(payment.getRequiredPrincipal().add(payment.getRequiredInterest()));
                currentPrincipal = BigDecimal.ZERO;
            }
            
            paymentNumber++;
        }

        return schedule;
    }
}