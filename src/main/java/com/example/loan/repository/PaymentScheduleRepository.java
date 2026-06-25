package com.example.loan.repository;

import com.example.loan.entity.PaymentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentScheduleRepository extends JpaRepository<PaymentSchedule, Long> {
    List<PaymentSchedule> findByLoanIdOrderByPaymentNumber(Long loanId);
    void deleteByLoanId(Long loanId);
}
