package com.example.loan.service;

import com.example.loan.dto.*;
import com.example.loan.entity.*;
import com.example.loan.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final PaymentScheduleRepository scheduleRepository;
    private final PaymentOperationRepository operationRepository;
    private final LoanCalculationService calculationService;

    /**
     * Создание нового кредита с генерацией планового графика
     */
    @Transactional
    public LoanResponse createLoan(CreateLoanRequest request) {
        Loan loan = Loan.builder()
                .amount(request.getAmount())
                .termMonths(request.getTermMonths())
                .interestRate(request.getInterestRate())
                .startDate(request.getStartDate())
                .remainingPrincipal(request.getAmount())
                .build();

        loan = loanRepository.save(loan);

        List<PaymentSchedule> schedule = calculationService.generateSchedule(loan);
        scheduleRepository.saveAll(schedule);

        return mapToResponse(loan, null);
    }

    /**
     * Внесение платежа (планового или досрочного)
     */
    @Transactional
    public LoanResponse makePayment(Long loanId, MakePaymentRequest request) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Кредит не найден"));

        BigDecimal paymentAmount = request.getAmount();
        LocalDate paymentDate = request.getPaymentDate();

        List<PaymentSchedule> schedule = scheduleRepository
                .findByLoanIdOrderByPaymentNumber(loanId);

        PaymentOperation.OperationType operationType = determineOperationType(
                paymentDate, schedule);

        // Находим платеж, к которому нужно применить эту оплату
        PaymentSchedule targetPayment = findTargetPayment(schedule, paymentDate);

        BigDecimal remainingAmount = paymentAmount;
        BigDecimal totalPrincipalPaid = BigDecimal.ZERO;
        BigDecimal totalInterestPaid = BigDecimal.ZERO;

        if (targetPayment != null) {
            // Рассчитываем, сколько ещё нужно заплатить
            BigDecimal remainingInterest = targetPayment.getRequiredInterest()
                    .subtract(targetPayment.getPaidInterest());
            BigDecimal remainingPrincipal = targetPayment.getRequiredPrincipal()
                    .subtract(targetPayment.getPaidPrincipal());

            // Сначала гасим проценты
            if (remainingAmount.compareTo(remainingInterest) >= 0) {
                // Платим все оставшиеся проценты
                totalInterestPaid = remainingInterest;
                targetPayment.setPaidInterest(targetPayment.getRequiredInterest());
                remainingAmount = remainingAmount.subtract(remainingInterest);

                // Потом гасим основной долг
                if (remainingAmount.compareTo(remainingPrincipal) >= 0) {
                    // Платим весь оставшийся основной долг
                    totalPrincipalPaid = remainingPrincipal;
                    targetPayment.setPaidPrincipal(targetPayment.getRequiredPrincipal());
                    remainingAmount = remainingAmount.subtract(remainingPrincipal);
                    targetPayment.setIsPaid(true);
                    
                    // Убираем просрочки, если они были
                    targetPayment.setOverduePrincipal(BigDecimal.ZERO);
                    targetPayment.setOverdueInterest(BigDecimal.ZERO);
                } else {
                    // Платим только часть основного долга
                    totalPrincipalPaid = remainingAmount;
                    targetPayment.setPaidPrincipal(
                            targetPayment.getPaidPrincipal().add(remainingAmount));
                    remainingAmount = BigDecimal.ZERO;
                    
                    // Пересчитываем просрочку по основному долгу
                    BigDecimal newOverduePrincipal = targetPayment.getRequiredPrincipal()
                            .subtract(targetPayment.getPaidPrincipal());
                    targetPayment.setOverduePrincipal(newOverduePrincipal);
                }
            } else {
                // Платим только часть процентов
                totalInterestPaid = remainingAmount;
                targetPayment.setPaidInterest(
                        targetPayment.getPaidInterest().add(remainingAmount));
                remainingAmount = BigDecimal.ZERO;

                // Пересчитываем просрочки
                BigDecimal newOverdueInterest = targetPayment.getRequiredInterest()
                        .subtract(targetPayment.getPaidInterest());
                targetPayment.setOverdueInterest(newOverdueInterest);
                
                // Основной долг весь в просрочке (если ещё не оплачен)
                BigDecimal newOverduePrincipal = targetPayment.getRequiredPrincipal()
                        .subtract(targetPayment.getPaidPrincipal());
                targetPayment.setOverduePrincipal(newOverduePrincipal);
            }

            targetPayment.setPaidPayment(
                    targetPayment.getPaidPrincipal().add(targetPayment.getPaidInterest()));
        }

        scheduleRepository.saveAll(schedule);

        // Создаем запись об операции
        PaymentOperation operation = PaymentOperation.builder()
                .loan(loan)
                .operationDate(paymentDate)
                .operationType(operationType)
                .amount(paymentAmount)
                .principalPart(totalPrincipalPaid)
                .interestPart(totalInterestPaid)
                .build();

        operationRepository.save(operation);

        // Обновляем остаток долга
        loan.setRemainingPrincipal(loan.getRemainingPrincipal().subtract(totalPrincipalPaid));
        loanRepository.save(loan);

        // Если это досрочное погашение — пересчитываем график
        if (operationType == PaymentOperation.OperationType.EARLY) {
            recalculateSchedule(loan, paymentDate);
        }

        return mapToResponse(loan, null);
    }

    /**
     * Находит платеж, к которому нужно применить оплату
     * Логика:
     * 1. Ищем точное совпадение по дате
     * 2. Иначе ищем первый просроченный неоплаченный платеж (дата <= paymentDate)
     * 3. Иначе ищем первый будущий неоплаченный платеж
     */
    private PaymentSchedule findTargetPayment(List<PaymentSchedule> schedule, LocalDate paymentDate) {
        // 1. Точное совпадение по дате
        for (PaymentSchedule entry : schedule) {
            if (entry.getPaymentDate().equals(paymentDate)) {
                return entry;
            }
        }

        // 2. Первый просроченный неоплаченный платеж
        for (PaymentSchedule entry : schedule) {
            if (!entry.getIsPaid() && entry.getPaymentDate().isBefore(paymentDate)) {
                return entry;
            }
        }

        // 3. Первый будущий неоплаченный платеж
        for (PaymentSchedule entry : schedule) {
            if (!entry.getIsPaid() && entry.getPaymentDate().isAfter(paymentDate)) {
                return entry;
            }
        }

        return null;
    }

    /**
     * Получить информацию о кредите с графиком и операциями на конкретную дату
     */
    @Transactional(readOnly = true)
    public LoanResponse getLoan(Long loanId, LocalDate date) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Кредит не найден"));
        return mapToResponse(loan, date);
    }

    /**
     * Получить информацию о кредите (без фильтрации по дате)
     */
    @Transactional(readOnly = true)
    public LoanResponse getLoan(Long loanId) {
        return getLoan(loanId, null);
    }

    /**
     * Получить все кредиты
     */
    @Transactional(readOnly = true)
    public List<LoanResponse> getAllLoans() {
        return loanRepository.findAll().stream()
                .map(loan -> mapToResponse(loan, null))
                .collect(Collectors.toList());
    }

    /**
     * Определяет тип операции (плановая или досрочная)
     */
    private PaymentOperation.OperationType determineOperationType(
            LocalDate paymentDate, List<PaymentSchedule> schedule) {

        boolean isScheduledDate = schedule.stream()
                .anyMatch(entry -> entry.getPaymentDate().equals(paymentDate));

        return isScheduledDate
                ? PaymentOperation.OperationType.SCHEDULED
                : PaymentOperation.OperationType.EARLY;
    }

    /**
     * Пересчитывает график после досрочного погашения
     */
    private void recalculateSchedule(Loan loan, LocalDate earlyPaymentDate) {
        List<PaymentSchedule> currentSchedule = scheduleRepository
                .findByLoanIdOrderByPaymentNumber(loan.getId());

        List<PaymentSchedule> pastPayments = currentSchedule.stream()
                .filter(entry -> entry.getPaymentDate().isBefore(earlyPaymentDate)
                        || entry.getPaymentDate().equals(earlyPaymentDate))
                .collect(Collectors.toList());

        List<PaymentSchedule> futurePayments = currentSchedule.stream()
                .filter(entry -> entry.getPaymentDate().isAfter(earlyPaymentDate))
                .collect(Collectors.toList());

        scheduleRepository.deleteAll(futurePayments);

        int remainingMonths = futurePayments.size();
        if (remainingMonths > 0) {
            Loan virtualLoan = Loan.builder()
                    .remainingPrincipal(loan.getRemainingPrincipal())
                    .interestRate(loan.getInterestRate())
                    .termMonths(remainingMonths)
                    .startDate(earlyPaymentDate)
                    .build();

            List<PaymentSchedule> newSchedule = calculationService.generateSchedule(virtualLoan);

            int startNumber = pastPayments.size() + 1;
            for (int i = 0; i < newSchedule.size(); i++) {
                PaymentSchedule entry = newSchedule.get(i);
                entry.setLoan(loan);
                entry.setPaymentNumber(startNumber + i);
            }

            scheduleRepository.saveAll(newSchedule);
        }
    }

    /**
     * Преобразует сущность Loan в DTO для ответа
     */
    private LoanResponse mapToResponse(Loan loan, LocalDate filterDate) {
        List<PaymentSchedule> schedule = scheduleRepository
                .findByLoanIdOrderByPaymentNumber(loan.getId());

        if (filterDate != null) {
            schedule = schedule.stream()
                    .filter(entry -> !entry.getPaymentDate().isAfter(filterDate))
                    .collect(Collectors.toList());
        }

        List<PaymentOperation> operations = operationRepository
                .findByLoanIdOrderByOperationDateAsc(loan.getId());

        if (filterDate != null) {
            operations = operations.stream()
                    .filter(op -> !op.getOperationDate().isAfter(filterDate))
                    .collect(Collectors.toList());
        }

        List<ScheduleEntryResponse> scheduleResponse = schedule.stream()
                .map(entry -> ScheduleEntryResponse.builder()
                        .paymentNumber(entry.getPaymentNumber())
                        .paymentDate(entry.getPaymentDate())
                        .requiredPrincipal(entry.getRequiredPrincipal())
                        .requiredInterest(entry.getRequiredInterest())
                        .requiredPayment(entry.getRequiredPayment())
                        .paidPrincipal(entry.getPaidPrincipal())
                        .paidInterest(entry.getPaidInterest())
                        .paidPayment(entry.getPaidPayment())
                        .overduePrincipal(entry.getOverduePrincipal())
                        .overdueInterest(entry.getOverdueInterest())
                        .isPaid(entry.getIsPaid())
                        .build())
                .collect(Collectors.toList());

        List<OperationResponse> operationsResponse = operations.stream()
                .map(op -> OperationResponse.builder()
                        .id(op.getId())
                        .operationDate(op.getOperationDate())
                        .operationType(op.getOperationType().name())
                        .amount(op.getAmount())
                        .principalPart(op.getPrincipalPart())
                        .interestPart(op.getInterestPart())
                        .build())
                .collect(Collectors.toList());

        return LoanResponse.builder()
                .id(loan.getId())
                .amount(loan.getAmount())
                .termMonths(loan.getTermMonths())
                .interestRate(loan.getInterestRate())
                .startDate(loan.getStartDate())
                .remainingPrincipal(loan.getRemainingPrincipal())
                .schedule(scheduleResponse)
                .operations(operationsResponse)
                .build();
    }
}