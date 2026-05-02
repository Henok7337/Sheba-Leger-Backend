package com.shebaledger.core.financial.service;

import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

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
        UUID uuid = parseMemberId(memberId);
        log.debug("Fetching financial summary for member: {}", uuid);

        return memberRepository.findById(uuid)
                .map(member -> new MemberFinancialSummary(
                        member.getTotalShares() != null ? member.getTotalShares() : BigDecimal.ZERO,
                        member.getTotalSavings() != null ? member.getTotalSavings() : BigDecimal.ZERO,
                        calculateSocialFundContribution(uuid),
                        "ETB"
                ))
                .orElseThrow(() -> {
                    log.warn("Member not found: {}", uuid);
                    return new IllegalArgumentException("Member not found: " + memberId);
                });
    }

    /**
     * Retrieves the active loan for a member (if any).
     * @param memberId The authenticated member's ID
     * @return LoanSnapshot or null if no active loan exists
     */
    public LoanSnapshot getActiveLoan(String memberId) {
        UUID uuid = parseMemberId(memberId);
        log.debug("Fetching active loan for member: {}", uuid);

        return memberRepository.findById(uuid)
                .flatMap(member -> loanRepository.findByMember_IdAndStatus(uuid, Loan.LoanStatus.ACTIVE)
                        .stream()
                        .findFirst()
                        .map(this::createLoanSnapshot))
                .orElse(null);
    }

    private UUID parseMemberId(String memberId) {
        try {
            return UUID.fromString(memberId);
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid member ID format: {}", memberId);
            throw new IllegalArgumentException("Invalid member ID format: " + memberId, ex);
        }
    }

    /**
     * Helper: Calculate social fund contribution for a member
     * (In a real VSLA, this might come from a SocialFund table)
     */
    private BigDecimal calculateSocialFundContribution(UUID memberId) {
        // Placeholder: In production, query the SocialFund table or calculated field
        // For now, return BigDecimal.ZERO
        return BigDecimal.ZERO;
    }

    /**
     * Helper: Create a LoanSnapshot from a Loan entity
     */
    private LoanSnapshot createLoanSnapshot(Loan loan) {
        LocalDate dueDate = loan.getDueDate() != null
                ? LocalDate.ofInstant(loan.getDueDate(), ZoneId.systemDefault())
                : null;
        return new LoanSnapshot(
                loan.getPrincipal() != null ? loan.getPrincipal() : BigDecimal.ZERO,
                loan.getAmountRepaid() != null ? loan.getAmountRepaid() : BigDecimal.ZERO,
                loan.getInterestAccrued() != null ? loan.getInterestAccrued() : BigDecimal.ZERO,
                dueDate,
                loan.getStatus() != null ? loan.getStatus().name() : null
        );
    }

    /**
     * Data Transfer Object: Financial Summary
     */
    public record MemberFinancialSummary(
            BigDecimal totalShares,
            BigDecimal savingsBalance,
            BigDecimal socialFundContribution,
            String currency
    ) {
        public BigDecimal getTotalShares() { return totalShares; }
        public BigDecimal getSavingsBalance() { return savingsBalance; }
        public BigDecimal getSocialFundContribution() { return socialFundContribution; }
    }

    /**
     * Data Transfer Object: Loan Snapshot
     */
    public record LoanSnapshot(
            BigDecimal principal,
            BigDecimal amountRepaid,
            BigDecimal interestAccrued,
            LocalDate dueDate,
            String status
    ) {
        public BigDecimal getRemainingBalance() {
            if (principal == null) return BigDecimal.ZERO;
            BigDecimal repaid = amountRepaid != null ? amountRepaid : BigDecimal.ZERO;
            return principal.subtract(repaid);
        }
        public LocalDate getNextDueDate() { return dueDate; }
        public String getStatus() { return status; }
    }
}
