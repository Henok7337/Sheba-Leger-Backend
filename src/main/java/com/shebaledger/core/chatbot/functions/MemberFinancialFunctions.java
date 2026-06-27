package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.service.XGBoostModelService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.util.UUID;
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
    private final MemberRepository memberRepository;

    public MemberFinancialFunctions(FinancialIntelligenceService financialService,
                                   XGBoostModelService scoringService,
                                   MemberRepository memberRepository) {
        this.financialService = financialService;
        this.scoringService = scoringService;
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
    @Description("Explain credit score, risk category, and loan eligibility reasoning based on the XGBoost model")
    public Function<MemberRequest, CreditScoreResponse> getCreditScoreExplanation() {
        return request -> {
            String memberId = validateMemberId(request);
            // The chat session passes the Core Member UUID as the canonical id, but the XGBoost
            // scoring engine keys on the Identity user id, so translate here.
            Member member = memberRepository.findById(UUID.fromString(memberId))
                    .orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));
            var scoreResult = scoringService.evaluateMember(member.getIdentityUserId());
            return new CreditScoreResponse(
                    scoreResult.score(),
                    scoreResult.riskCategory(),
                    BigDecimal.valueOf(scoreResult.eligibilityLimit()),
                    scoreResult.recommendationText()
            );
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

