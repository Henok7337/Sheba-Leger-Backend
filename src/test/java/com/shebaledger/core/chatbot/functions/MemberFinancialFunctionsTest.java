package com.shebaledger.core.chatbot.functions;

import com.shebaledger.core.financial.service.FinancialIntelligenceService;
import com.shebaledger.core.service.XGBoostModelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class MemberFinancialFunctionsTest {

    @MockBean
    private FinancialIntelligenceService financialService;

    @MockBean
    private XGBoostModelService scoringService;

    @Autowired
    private Function<MemberFinancialFunctions.MemberRequest, MemberFinancialFunctions.MemberFinancialResponse> getMemberBalance;

    @Autowired
    private Function<MemberFinancialFunctions.MemberRequest, MemberFinancialFunctions.LoanResponse> getLoanStatus;

    @Autowired
    private Function<MemberFinancialFunctions.MemberRequest, MemberFinancialFunctions.CreditScoreResponse> getCreditScoreExplanation;

    @Test
    void getMemberBalance_withValidMemberId_returnsBalance() {
        // Given
        String memberId = "550e8400-e29b-41d4-a716-446655440000";
        String currency = "ETB";
        FinancialIntelligenceService.MemberSummary mockSummary = 
            new FinancialIntelligenceService.MemberSummary(1000.0, 5000.0, 500.0, currency);
        
        when(financialService.getMemberSummary(memberId)).thenReturn(mockSummary);

        // When
        MemberFinancialFunctions.MemberFinancialResponse response = getMemberBalance.apply(
            new MemberFinancialFunctions.MemberRequest(memberId));

        // Then
        assertThat(response.totalShares()).isEqualTo(1000.0);
        assertThat(response.savingsBalance()).isEqualTo(5000.0);
        assertThat(response.socialFundContribution()).isEqualTo(500.0);
        assertThat(response.currency()).isEqualTo(currency);
        
        verify(financialService, times(1)).getMemberSummary(memberId);
    }

    @Test
    void getMemberBalance_withNullMemberId_throwsNullPointerException() {
        // When & Then
        assertThatThrownBy(() -> getMemberBalance.apply(
            new MemberFinancialFunctions.MemberRequest(null)))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("memberId must be supplied");
    }

    @Test
    void getLoanStatus_withActiveLoan_returnsLoanDetails() {
        // Given
        String memberId = "550e8400-e29b-41d4-a716-446655440000";
        FinancialIntelligenceService.LoanStatus mockLoan = 
            new FinancialIntelligenceService.LoanStatus(2500.0, LocalDate.of(2026, 6, 15), "ACTIVE");
        
        when(financialService.getActiveLoan(memberId)).thenReturn(mockLoan);

        // When
        MemberFinancialFunctions.LoanResponse response = getLoanStatus.apply(
            new MemberFinancialFunctions.MemberRequest(memberId));

        // Then
        assertThat(response.remainingBalance()).isEqualTo(2500.0);
        assertThat(response.nextDueDate()).isEqualTo(LocalDate.of(2026, 6, 15));
        assertThat(response.status()).isEqualTo("ACTIVE");
        
        verify(financialService, times(1)).getActiveLoan(memberId);
    }

    @Test
    void getLoanStatus_withNoActiveLoan_returnsNoLoanFound() {
        // Given
        String memberId = "550e8400-e29b-41d4-a716-446655440000";
        
        when(financialService.getActiveLoan(memberId)).thenReturn(null);

        // When
        MemberFinancialFunctions.LoanResponse response = getLoanStatus.apply(
            new MemberFinancialFunctions.MemberRequest(memberId));

        // Then
        assertThat(response.remainingBalance()).isEqualTo(0.0);
        assertThat(response.nextDueDate()).isNull();
        assertThat(response.status()).isEqualTo("No active loan found");
        
        verify(financialService, times(1)).getActiveLoan(memberId);
    }

    @Test
    void getLoanStatus_withNullMemberId_throwsNullPointerException() {
        // When & Then
        assertThatThrownBy(() -> getLoanStatus.apply(
            new MemberFinancialFunctions.MemberRequest(null)))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("memberId must be supplied");
    }

    @Test
    void getCreditScoreExplanation_withValidMemberId_returnsCreditScore() {
        // Given
        String memberId = "550e8400-e29b-41d4-a716-446655440000";
        XGBoostModelService.CreditScoreResult mockResult = 
            new XGBoostModelService.CreditScoreResult(850, "LOW_RISK", 10000.0, "Excellent credit profile");
        
        when(scoringService.evaluateMember(memberId)).thenReturn(mockResult);

        // When
        MemberFinancialFunctions.CreditScoreResponse response = getCreditScoreExplanation.apply(
            new MemberFinancialFunctions.MemberRequest(memberId));

        // Then
        assertThat(response.score()).isEqualTo(850);
        assertThat(response.riskCategory()).isEqualTo("LOW_RISK");
        assertThat(response.eligibilityLimit()).isEqualTo(10000.0);
        assertThat(response.recommendationText()).isEqualTo("Excellent credit profile");
        
        verify(scoringService, times(1)).evaluateMember(memberId);
    }

    @Test
    void getCreditScoreExplanation_withNullMemberId_throwsNullPointerException() {
        // When & Then
        assertThatThrownBy(() -> getCreditScoreExplanation.apply(
            new MemberFinancialFunctions.MemberRequest(null)))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("memberId must be supplied");
    }

    @Test
    void getMemberBalance_withDifferentMembers_returnsCorrectData() {
        // Given
        String memberId1 = "550e8400-e29b-41d4-a716-446655440000";
        String memberId2 = "550e8400-e29b-41d4-a716-446655440001";
        
        FinancialIntelligenceService.MemberSummary summary1 = 
            new FinancialIntelligenceService.MemberSummary(1000.0, 5000.0, 500.0, "ETB");
        FinancialIntelligenceService.MemberSummary summary2 = 
            new FinancialIntelligenceService.MemberSummary(2000.0, 10000.0, 1000.0, "ETB");
        
        when(financialService.getMemberSummary(memberId1)).thenReturn(summary1);
        when(financialService.getMemberSummary(memberId2)).thenReturn(summary2);

        // When
        MemberFinancialFunctions.MemberFinancialResponse response1 = getMemberBalance.apply(
            new MemberFinancialFunctions.MemberRequest(memberId1));
        MemberFinancialFunctions.MemberFinancialResponse response2 = getMemberBalance.apply(
            new MemberFinancialFunctions.MemberRequest(memberId2));

        // Then
        assertThat(response1.totalShares()).isEqualTo(1000.0);
        assertThat(response2.totalShares()).isEqualTo(2000.0);
    }

    @Test
    void getCreditScoreExplanation_withDifferentRiskCategories_returnsAppropriateResponses() {
        // Given
        String lowRiskMemberId = "550e8400-e29b-41d4-a716-446655440000";
        String highRiskMemberId = "550e8400-e29b-41d4-a716-446655440001";
        
        XGBoostModelService.CreditScoreResult lowRiskResult = 
            new XGBoostModelService.CreditScoreResult(900, "LOW_RISK", 15000.0, "Excellent member");
        XGBoostModelService.CreditScoreResult highRiskResult = 
            new XGBoostModelService.CreditScoreResult(400, "HIGH_RISK", 1000.0, "Recent payment issues");
        
        when(scoringService.evaluateMember(lowRiskMemberId)).thenReturn(lowRiskResult);
        when(scoringService.evaluateMember(highRiskMemberId)).thenReturn(highRiskResult);

        // When
        MemberFinancialFunctions.CreditScoreResponse lowRiskResponse = getCreditScoreExplanation.apply(
            new MemberFinancialFunctions.MemberRequest(lowRiskMemberId));
        MemberFinancialFunctions.CreditScoreResponse highRiskResponse = getCreditScoreExplanation.apply(
            new MemberFinancialFunctions.MemberRequest(highRiskMemberId));

        // Then
        assertThat(lowRiskResponse.score()).isEqualTo(900);
        assertThat(lowRiskResponse.riskCategory()).isEqualTo("LOW_RISK");
        assertThat(highRiskResponse.score()).isEqualTo(400);
        assertThat(highRiskResponse.riskCategory()).isEqualTo("HIGH_RISK");
    }
}
