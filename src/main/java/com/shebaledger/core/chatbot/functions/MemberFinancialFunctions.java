package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.function.Function;

@Configuration
public class MemberFinancialFunctions {

    private final FinancialIntelligenceService financialService;

    public MemberFinancialFunctions(FinancialIntelligenceService financialService) {
        this.financialService = financialService;
    }

    /**
     * Tool 1: Get Member Balance & Shares
     * The AI will call this if the user asks about their savings.
     */
    @Bean
    @Description("Get the current savings, shares, and social fund balance for a specific VSLA member")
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
     * Tool 2: Get Loan Status
     * The AI will call this if the user asks about their debt or repayment.
     */
    @Bean
    @Description("Check the current loan balance, interest, and next repayment date for a member")
    public Function<MemberRequest, LoanResponse> getLoanStatus() {
        return request -> {
            var loan = financialService.getActiveLoan(request.memberId());
            if (loan == null) return new LoanResponse(0.0, null, "No active loan");
            
            return new LoanResponse(
                loan.getRemainingBalance(),
                loan.getNextDueDate(),
                "Active"
            );
        };
    }

    // DTOs for the AI to understand the structure
    public record MemberRequest(String memberId) {}
    public record MemberFinancialResponse(double shares, double savings, double socialFund, String currency) {}
    public record LoanResponse(double remainingAmount, String dueDate, String status) {}
}
