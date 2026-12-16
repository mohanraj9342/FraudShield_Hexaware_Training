package com.fraudshield.entity;

/**
 * Represents an online merchant processing payments through Meridian Pay.
 */
public class Merchant {
    private int merchantID;
    private String merchantName;
    private String category;

    public Merchant() {
    }

    public Merchant(int merchantID, String merchantName, String category) {
        setMerchantID(merchantID);
        setMerchantName(merchantName);
        setCategory(category);
    }

    public int getMerchantID() {
        return merchantID;
    }

    public void setMerchantID(int merchantID) {
        this.merchantID = EntityValidator.requirePositiveId(merchantID, "MerchantID");
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = EntityValidator.requireNonBlank(merchantName, "MerchantName");
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = EntityValidator.requireNonBlank(category, "Category");
    }

    @Override
    public String toString() {
        return "Merchant{id=" + merchantID + ", name='" + merchantName + "', category='" + category + "'}";
    }
}
