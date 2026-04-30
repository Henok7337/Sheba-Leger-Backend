package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.credit_scoring.service.XGBoostModelService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.function.Function;

/**
 * MemberFinancialFunctions provides the "Agentic" tools for ShebaBot.
 * It bridges the LLM with the Core Server's financial database and ML scoring engine.
 *
 * SECURITY: The tool request includes the authenticated memberId explicitly.
 * The chat service injects the memberId into the prompt so the model can only
 * use the current session's member identifier.
 */
@Configuration
public class MemberFinancialFunctions {

    private final FinancialIntelligenceService financialService;
    private final XGBoostModelService scoringService;

    public MemberFinancialFunctions(FinancialIntelligenceService financialService,
                                   XGBoostModelService scoringService) {
        this.financialService = financialService;
        this.scoringService = scoringService;
    }

    private String enforceAuthorizedMember(String requestedMemberId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getName() != null
                && !authentication.getName().equals(requestedMemberId)) {
            throw new IllegalArgumentException("Requested memberId does not match authenticated session");
        }
        return requestedMemberId;
    }

    @Bean
    @Description("Get current savings, shares, and social fund balance for the authenticated member")
    public Function<MemberRequest, MemberFinancialResponse> getMemberBalance() {
        return request -> {
            String memberId = enforceAuthorizedMember(request.memberId());
            var summary = financialService.getMemberSummary(memberId);
            return new MemberFinancialResponse(
                    summary.totalShares(),
                    summary.savingsBalance(),
                    summary.socialFundContribution(),
                    summary.currency()
            );
        };
    }

    @Bean
    @Description("Check loan balance, interest, and next repayment date for the member")
    public Function<MemberRequest, LoanResponse> getLoanStatus() {
        return request -> {
            String memberId = enforceAuthorizedMember(request.memberId());
            var loan = financialService.getActiveLoan(memberId);
            if (loan == null) {
                return new LoanResponse(0.0, null, "No active loan found");
            }
            return new LoanResponse(
                    loan.getRemainingBalance(),
                    loan.getNextDueDate(),
                    loan.getStatus()
            );
        };
    }

    @Bean
    @Description("Explain credit score, risk category, and loan eligibility reasoning based on the XGBoost model")
    public Function<MemberRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            String memberId = enforceAuthorizedMember(request.memberId());
            var scoreResult = scoringService.evaluateMember(memberId);
            return new CreditScoreResponse(
                    scoreResult.getScore(),
                    scoreResult.getRiskCategory(),
                    scoreResult.getEligibilityLimit(),
                    scoreResult.getRecommendationText()
            );
        };
    }

    public record MemberRequest(String memberId) {}

    public record MemberFinancialResponse(
            Double totalShares,
            Double savingsBalance,
            Double socialFundContribution,
            String currency
    ) {}

    public record LoanResponse(
            Double remainingBalance,
            java.time.LocalDate nextDueDate,
            String status
    ) {}

    public record CreditScoreResponse(
            Integer score,
            String riskCategory,
            Double eligibilityLimit,
            String recommendationText
    ) {}
}

