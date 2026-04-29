package com.shebaledger.core.financial.service;

import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * FinancialIntelligenceService provides real-time financial data retrieval for the AI chatbot.
 * It bridges the chatbot layer with the financial domain (Loan and Member entities).
 * 
 * This service is used by MemberFinancialFunctions to implement agentic tools:
 * - getMemberBalance(): Retrieves shares, savings, social fund
 * - getLoanStatus(): Retrieves active loan details
 * 
 * All methods are member-safe: they extract the member from repository and return
 * financial snapshots without exposing internal entity references.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinancialIntelligenceService {

    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;

    /**
     * Retrieves a financial summary for a member.
     * @param memberId The authenticated member's ID
     * @return MemberFinancialSummary containing shares, savings, and social fund balance
     */
    public MemberFinancialSummary getMemberSummary(String memberId) {
        log.debug("Fetching financial summary for member: {}", memberId);

        return memberRepository.findById(memberId)
                .map(member -> new MemberFinancialSummary(
                        member.getTotalShares() != null ? member.getTotalShares().doubleValue() : 0.0,
                        member.getTotalSavings() != null ? member.getTotalSavings().doubleValue() : 0.0,
                        calculateSocialFundContribution(memberId),
                        "ETB"
                ))
                .orElseThrow(() -> {
                    log.warn("Member not found: {}", memberId);
                    return new IllegalArgumentException("Member not found: " + memberId);
                });
    }

    /**
     * Retrieves the active loan for a member (if any).
     * @param memberId The authenticated member's ID
     * @return LoanSnapshot or null if no active loan exists
     */
    public LoanSnapshot getActiveLoan(String memberId) {
        log.debug("Fetching active loan for member: {}", memberId);

        return memberRepository.findById(memberId)
                .flatMap(member -> loanRepository.findByMember_IdAndStatus(memberId, "ACTIVE")
                        .stream()
                        .findFirst()
                        .map(loan -> createLoanSnapshot(loan)))
                .orElse(null);
    }

    /**
     * Helper: Calculate social fund contribution for a member
     * (In a real VSLA, this might come from a SocialFund table)
     */
    private Double calculateSocialFundContribution(String memberId) {
        // Placeholder: In production, query the SocialFund table or calculated field
        // For now, return 0.0
        return 0.0;
    }

    /**
     * Helper: Create a LoanSnapshot from a Loan entity
     */
    private LoanSnapshot createLoanSnapshot(Loan loan) {
        return new LoanSnapshot(
                loan.getPrincipal() != null ? loan.getPrincipal().doubleValue() : 0.0,
                loan.getAmountRepaid() != null ? loan.getAmountRepaid().doubleValue() : 0.0,
                loan.getInterestAccrued() != null ? loan.getInterestAccrued().doubleValue() : 0.0,
                loan.getDueDate(),
                loan.getStatus()
        );
    }

    /**
     * Data Transfer Object: Financial Summary
     */
    public record MemberFinancialSummary(
            Double totalShares,
            Double savingsBalance,
            Double socialFundContribution,
            String currency
    ) {
        public Double getTotalShares() { return totalShares; }
        public Double getSavingsBalance() { return savingsBalance; }
        public Double getSocialFundContribution() { return socialFundContribution; }
    }

    /**
     * Data Transfer Object: Loan Snapshot
     */
    public record LoanSnapshot(
            Double principal,
            Double amountRepaid,
            Double interestAccrued,
            LocalDate dueDate,
            String status
    ) {
        public Double getRemainingBalance() { 
            return principal != null ? principal - (amountRepaid != null ? amountRepaid : 0.0) : 0.0; 
        }
        public LocalDate getNextDueDate() { return dueDate; }
        public String getStatus() { return status; }
    }
}
