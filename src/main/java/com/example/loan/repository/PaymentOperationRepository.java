package com.example.loan.repository;

import com.example.loan.entity.PaymentOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentOperationRepository extends JpaRepository<PaymentOperation, Long> {
    List<PaymentOperation> findByLoanIdOrderByOperationDateAsc(Long loanId);
}

