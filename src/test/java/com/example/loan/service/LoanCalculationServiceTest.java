package com.example.loan.service;

import com.example.loan.entity.Loan;
import com.example.loan.entity.PaymentSchedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тесты LoanCalculationService")
class LoanCalculationServiceTest {

    private LoanCalculationService calculationService;

    @BeforeEach
    void setUp() {
        calculationService = new LoanCalculationService();
    }

    @Test
    @DisplayName("Расчет аннуитетного платежа: 1 млн, 12 мес, 15%")
    void calculateAnnuityPayment_standardCase() {
        BigDecimal principal = new BigDecimal("1000000");
        BigDecimal annualRate = new BigDecimal("15");
        int termMonths = 12;

        BigDecimal payment = calculationService.calculateAnnuityPayment(principal, annualRate, termMonths);

        assertEquals(0, payment.compareTo(new BigDecimal("90258.31")),
                "Платеж должен быть 90258.31 руб");
    }

    @Test
    @DisplayName("Расчет аннуитетного платежа: 0 месяцев возвращает всю сумму")
    void calculateAnnuityPayment_zeroTerm() {
        BigDecimal principal = new BigDecimal("100000");
        BigDecimal annualRate = new BigDecimal("10");
        int termMonths = 0;

        BigDecimal payment = calculationService.calculateAnnuityPayment(principal, annualRate, termMonths);

        assertEquals(0, payment.compareTo(principal),
                "При сроке 0 месяцев платеж должен равняться сумме кредита");
    }

    @Test
    @DisplayName("Генерация графика: ровно 12 платежей для 12 месяцев")
    void generateSchedule_createsExactly12Payments() {
        Loan loan = Loan.builder()
                .remainingPrincipal(new BigDecimal("1000000"))
                .interestRate(new BigDecimal("15"))
                .termMonths(12)
                .startDate(LocalDate.of(2026, 1, 1))
                .build();

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);

        assertEquals(12, schedule.size(),
                "График должен содержать ровно 12 платежей, но получено: " + schedule.size());
    }

    @Test
    @DisplayName("Сумма всех основных частей равна сумме кредита")
    void generateSchedule_totalPrincipalEqualsLoanAmount() {
        BigDecimal loanAmount = new BigDecimal("1000000");
        Loan loan = Loan.builder()
                .remainingPrincipal(loanAmount)
                .interestRate(new BigDecimal("15"))
                .termMonths(12)
                .startDate(LocalDate.of(2026, 1, 1))
                .build();

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);

        BigDecimal totalPrincipal = schedule.stream()
                .map(PaymentSchedule::getRequiredPrincipal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, totalPrincipal.compareTo(loanAmount),
                "Сумма всех основных частей должна равняться сумме кредита. Получено: " + totalPrincipal);
    }

    @Test
    @DisplayName("Каждый платеж имеет положительную основную часть и проценты")
    void generateSchedule_allPartsPositive() {
        Loan loan = Loan.builder()
                .remainingPrincipal(new BigDecimal("1000000"))
                .interestRate(new BigDecimal("15"))
                .termMonths(12)
                .startDate(LocalDate.of(2026, 1, 1))
                .build();

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);

        for (PaymentSchedule entry : schedule) {
            assertTrue(entry.getRequiredPrincipal().compareTo(BigDecimal.ZERO) > 0,
                    "Основная часть должна быть положительной");
            assertTrue(entry.getRequiredInterest().compareTo(BigDecimal.ZERO) > 0,
                    "Проценты должны быть положительными");
        }
    }

    @Test
    @DisplayName("Даты платежей идут последовательно по месяцам")
    void generateSchedule_datesAreSequential() {
        Loan loan = Loan.builder()
                .remainingPrincipal(new BigDecimal("100000"))
                .interestRate(new BigDecimal("12"))
                .termMonths(6)
                .startDate(LocalDate.of(2026, 1, 1))
                .build();

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);

        for (int i = 1; i < schedule.size(); i++) {
            LocalDate prevDate = schedule.get(i - 1).getPaymentDate();
            LocalDate currDate = schedule.get(i).getPaymentDate();
            assertTrue(currDate.isAfter(prevDate),
                    "Каждая следующая дата должна быть позже предыдущей");
        }
    }

    @Test
    @DisplayName("Каждый платеж = основная часть + проценты")
    void generateSchedule_paymentEqualsPrincipalPlusInterest() {
        Loan loan = Loan.builder()
                .remainingPrincipal(new BigDecimal("500000"))
                .interestRate(new BigDecimal("20"))
                .termMonths(24)
                .startDate(LocalDate.of(2026, 1, 1))
                .build();

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);

        for (PaymentSchedule entry : schedule) {
            assertEquals(0, entry.getRequiredPayment()
                    .compareTo(entry.getRequiredPrincipal().add(entry.getRequiredInterest())),
                    "Платеж = основная часть + проценты");
        }
    }
}
