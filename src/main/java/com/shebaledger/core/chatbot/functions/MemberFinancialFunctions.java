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
 * SECURITY FIX: Tools now use EmptyRequest and securely extract memberId from JWT context.
 * This prevents LLM prompt injection attacks that attempt to query other members' data.
 * The LLM cannot manipulate the user ID - it's always derived from SecurityContextHolder.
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
     * Securely extracts the authenticated member ID from the JWT token.
     * This ensures that tools can never be exploited to access other members' data.
     * @return The member ID from the current security context
     */
    private String getSecureMemberId() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    /**
     * Tool 1: Real-time Balance Retrieval
     * SECURITY: Takes EmptyRequest so LLM cannot inject memberId
     */
    @Bean
    @Description("Get current savings, shares, and social fund balance for the authenticated member")
    public Function<EmptyRequest, MemberFinancialResponse> getMemberBalance() {
        return request -> {
            String memberId = getSecureMemberId();
            var summary = financialService.getMemberSummary(memberId);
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
     * SECURITY: Takes EmptyRequest so LLM cannot inject memberId
     */
    @Bean
    @Description("Check loan balance, interest, and next repayment date for the member")
    public Function<EmptyRequest, LoanResponse> getLoanStatus() {
        return request -> {
            String memberId = getSecureMemberId();
            var loan = financialService.getActiveLoan(memberId);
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
     * SECURITY: Takes EmptyRequest so LLM cannot inject memberId
     */
    @Bean
    @Description("Explain credit score, risk category, and loan eligibility reasoning based on the XGBoost model")
    public Function<EmptyRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            String memberId = getSecureMemberId();
            var scoreResult = scoringService.evaluateMember(memberId);
            return new CreditScoreResponse(
                scoreResult.getScore(), 
                scoreResult.getRiskCategory(),
                scoreResult.getEligibilityLimit(),
                scoreResult.getRecommendationText() // Explains 'Why' (e.g., late attendance)
            );
        };
    }

    // --- DTOs for Tool Communication ---
    
    /**
     * EmptyRequest: The LLM sends this without any parameters.
     * All context (memberId) is obtained securely from SecurityContextHolder.
     * This is the key security fix against prompt injection attacks.
     */
    public record EmptyRequest() {}
    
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
