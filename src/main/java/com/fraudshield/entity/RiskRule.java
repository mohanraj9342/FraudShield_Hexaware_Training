package com.fraudshield.entity;

import java.math.BigDecimal;

/**
 * Represents a configurable fraud detection rule.
 */
public class RiskRule {
    private int ruleID;
    private String ruleName;
    private BigDecimal threshold;
    private boolean active = true;

    public RiskRule() {
    }

    public RiskRule(int ruleID, String ruleName, BigDecimal threshold, boolean active) {
        setRuleID(ruleID);
        setRuleName(ruleName);
        setThreshold(threshold);
        setActive(active);
    }

    public int getRuleID() {
        return ruleID;
    }

    public void setRuleID(int ruleID) {
        this.ruleID = EntityValidator.requirePositiveId(ruleID, "RuleID");
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = EntityValidator.requireNonBlank(ruleName, "RuleName");
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public void setThreshold(BigDecimal threshold) {
        this.threshold = EntityValidator.requireNonNegative(threshold, "Threshold");
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "RiskRule{id=" + ruleID + ", name='" + ruleName + "', threshold=" + threshold + ", active=" + active + "}";
    }
}
