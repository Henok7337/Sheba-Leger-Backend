package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.credit_scoring.service.XGBoostModelService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.function.Function;

/**
 * MemberFinancialFunctions provides the "Agentic" tools for ShebaBot.
 * It bridges the LLM with the Core Server's financial database and ML scoring engine.
 * * Safety: The memberId is injected by ShebaChatService from the JWT context,
 * ensuring users can only query their own data.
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

    /**
     * Tool 1: Real-time Balance Retrieval
     */
    @Bean
    @Description("Get current savings, shares, and social fund balance for the authenticated member")
    public Function<MemberRequest, MemberFinancialResponse> getMemberBalance() {
        return request -> {
            var summary = financialService.getMemberSummary(request.memberId());
            return new MemberFinancialResponse(
                summary.getTotalShares(),
                summary.getSavingsBalance(),
                summary.getSocialFundContribution(),
                "ETB"
            );
        };
    }

    /**
     * Tool 2: Active Loan Tracking
     */
    @Bean
    @Description("Check loan balance, interest, and next repayment date for the member")
    public Function<MemberRequest, LoanResponse> getLoanStatus() {
        return request -> {
            var loan = financialService.getActiveLoan(request.memberId());
            if (loan == null) return new LoanResponse(0.0, null, "No active loan found");
            
            return new LoanResponse(
                loan.getRemainingBalance(),
                loan.getNextDueDate(),
                "Active"
            );
        };
    }

    /**
     * Tool 3: Predictive Financial Counseling (XGBoost Integration)
     * This fulfills the requirement for the AI to explain creditworthiness.
     */
    @Bean
    @Description("Explain credit score, risk category, and loan eligibility reasoning based on the XGBoost model")
    public Function<MemberRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            var scoreResult = scoringService.evaluateMember(request.memberId());
            return new CreditScoreResponse(
                scoreResult.getScore(), 
                scoreResult.getRiskCategory(),
                scoreResult.getEligibilityLimit(),
                scoreResult.getRecommendationText() // Explains 'Why' (e.g., late attendance)
            );
        };
    }

    // --- DTOs for Intent Mapping ---
    
    public record MemberRequest(String memberId) {}
    
    public record MemberFinancialResponse(
        double shares, 
        double savings, 
        double socialFund, 
        String currency
    ) {}
    
    public record LoanResponse(
        double remainingAmount, 
        String dueDate, 
        String status
    ) {}
    
    public record CreditScoreResponse(
        double score, 
        String riskLevel, 
        double maxLoanLimit, 
        String explanation
    ) {}
}
