package com.example.loan.controller;

import com.example.loan.dto.CreateLoanRequest;
import com.example.loan.dto.LoanResponse;
import com.example.loan.dto.MakePaymentRequest;
import com.example.loan.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    /**
     * Создать новый кредит
     * POST /api/loans
     */
    @PostMapping
    public ResponseEntity<LoanResponse> createLoan(@RequestBody CreateLoanRequest request) {
        LoanResponse response = loanService.createLoan(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Внести платеж по кредиту
     * POST /api/loans/{loanId}/payments
     */
    @PostMapping("/{loanId}/payments")
    public ResponseEntity<LoanResponse> makePayment(
            @PathVariable Long loanId,
            @RequestBody MakePaymentRequest request) {
        LoanResponse response = loanService.makePayment(loanId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить информацию о кредите с графиком и операциями на конкретную дату
     * GET /api/loans/{loanId}?date=2026-06-24
     */
    @GetMapping("/{loanId}")
    public ResponseEntity<LoanResponse> getLoan(
            @PathVariable Long loanId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LoanResponse response = loanService.getLoan(loanId, date);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить все кредиты
     * GET /api/loans
     */
    @GetMapping
    public ResponseEntity<List<LoanResponse>> getAllLoans() {
        List<LoanResponse> responses = loanService.getAllLoans();
        return ResponseEntity.ok(responses);
    }
}