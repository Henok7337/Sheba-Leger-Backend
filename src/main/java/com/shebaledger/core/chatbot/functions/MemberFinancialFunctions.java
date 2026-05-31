package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.repository.MemberRepository;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * MemberFinancialFunctions provides the "Agentic" tools for ShebaBot.
 * It bridges the LLM with the Core Server's financial database and scoring data.
 *
 * SECURITY: The tool request includes the authenticated memberId explicitly.
 * The chat service injects the memberId into the prompt so the model can only
 * use the current session's member identifier.
 */
@Configuration
public class MemberFinancialFunctions {

    private final FinancialIntelligenceService financialService;
    private final MemberRepository memberRepository;

    public MemberFinancialFunctions(FinancialIntelligenceService financialService,
                                    MemberRepository memberRepository) {
        this.financialService = financialService;
        this.memberRepository = memberRepository;
    }

    @Bean
    @Description("Get current savings and shares balance for the authenticated member")
    public Function<MemberRequest, MemberFinancialResponse> getMemberBalance() {
        return request -> {
            String memberId = validateMemberId(request);
            var summary = financialService.getMemberSummary(memberId);
            return new MemberFinancialResponse(
                    summary.totalShares(),
                    summary.savingsBalance(),
                    summary.currency()
            );
        };
    }

    @Bean
    @Description("Check loan balance, interest, and next repayment date for the member")
    public Function<MemberRequest, LoanResponse> getLoanStatus() {
        return request -> {
            String memberId = validateMemberId(request);
            var loan = financialService.getActiveLoan(memberId);
            if (loan == null) {
                return new LoanResponse(BigDecimal.ZERO, null, "No active loan found");
            }
            return new LoanResponse(
                    loan.getRemainingBalance(),
                    loan.getNextDueDate(),
                    loan.getStatus()
            );
        };
    }

    @Bean
    @Description("Explain credit score, risk category, and loan eligibility for the authenticated member")
    public Function<MemberRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            String memberId = validateMemberId(request);
            // Use the consistency score maintained by the identity server's scoring engine
            int score = memberRepository.findByIdentityUserId(memberId)
                    .map(m -> m.getConsistencyScore() != null ? m.getConsistencyScore() : 50)
                    .orElse(50);

            String riskCategory = score >= 75 ? "LOW RISK"
                    : score >= 50 ? "MEDIUM RISK"
                    : score >= 25 ? "FAIR RISK"
                    : "HIGH RISK";

            double eligibilityLimit = score >= 75 ? 20_000.0
                    : score >= 50 ? 8_000.0
                    : score >= 25 ? 2_000.0
                    : 500.0;

            String recommendation = score >= 75
                    ? "Excellent credit profile — eligible for the highest loan tier."
                    : score >= 50
                    ? "Good standing — consistent repayments and attendance will unlock higher loan limits."
                    : score >= 25
                    ? "Maintain savings contributions and address any overdue loans to move to a better risk tier."
                    : "Increase savings and ensure loan repayments are made on time to improve your credit standing.";

            return new CreditScoreResponse(score, riskCategory, BigDecimal.valueOf(eligibilityLimit), recommendation);
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MemberRequest(String memberId) {}

    private String validateMemberId(MemberRequest request) {
        Assert.notNull(request, "MemberRequest must not be null");
        Assert.hasText(request.memberId(), "memberId is required for financial tool execution");
        return request.memberId();
    }

    public record MemberFinancialResponse(
            BigDecimal totalShares,
            BigDecimal savingsBalance,
            String currency
    ) {}

    public record LoanResponse(
            BigDecimal remainingBalance,
            java.time.LocalDate nextDueDate,
            String status
    ) {}

    public record CreditScoreResponse(
            Integer score,
            String riskCategory,
            BigDecimal eligibilityLimit,
            String recommendationText
    ) {}
}
