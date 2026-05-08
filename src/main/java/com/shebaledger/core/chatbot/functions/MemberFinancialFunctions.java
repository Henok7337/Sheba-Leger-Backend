package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.service.XGBoostModelService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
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

    @Bean
    @Description("Get current savings and shares balance for the authenticated member")
    public Function<MemberRequest, MemberFinancialResponse> getMemberBalance() {
        return request -> {
            String memberId = currentMemberId();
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
            String memberId = currentMemberId();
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
    @Description("Explain credit score, risk category, and loan eligibility reasoning based on the XGBoost model")
    public Function<MemberRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            String memberId = currentMemberId();
            var scoreResult = scoringService.evaluateMember(memberId);
            return new CreditScoreResponse(
                    scoreResult.score(),
                    scoreResult.riskCategory(),
                    BigDecimal.valueOf(scoreResult.eligibilityLimit()),
                    scoreResult.recommendationText()
            );
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MemberRequest() {}

    private String currentMemberId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new IllegalStateException("Authenticated member identifier is required for financial tool execution");
        }
        return authentication.getName();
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

