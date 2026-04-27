package com.shebaledger.core.model;

import com.fasterxml.jackson.databind.JsonNode;

public class FraudAssessment {

    private final double riskScore;
    private final String reason;
    private final String filterName;
    private String severity;
    private JsonNode evidenceData;

    public FraudAssessment(double riskScore, String reason) {
        this(riskScore, reason, null);
    }

    public FraudAssessment(double riskScore, String reason, String filterName) {
        this.riskScore = riskScore;
        this.reason = reason;
        this.filterName = filterName;
    }

    public static FraudAssessmentBuilder builder() {
        return new FraudAssessmentBuilder();
    }

    public double getRiskScore() {
        return this.riskScore;
    }

    public String getReason() {
        return this.reason;
    }

    public String getFilterName() {
        return this.filterName;
    }

    public String getSeverity() {
        return this.severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public JsonNode getEvidenceData() {
        return this.evidenceData;
    }

    public void setEvidenceData(JsonNode evidenceData) {
        this.evidenceData = evidenceData;
    }

    public static class FraudAssessmentBuilder {
        private double riskScore;
        private String reason;
        private String filterName;

        public FraudAssessmentBuilder riskScore(double riskScore) {
            this.riskScore = riskScore;
            return this;
        }

        public FraudAssessmentBuilder reason(String reason) {
            this.reason = reason;
            return this;
        }

        public FraudAssessmentBuilder filterName(String filterName) {
            this.filterName = filterName;
            return this;
        }

        public FraudAssessment build() {
            return new FraudAssessment(riskScore, reason, filterName);
        }
    }
}
