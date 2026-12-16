package com.fraudshield.entity;

import java.util.Set;

/**
 * Represents a payment card owned by a customer.
 */
public class Card {
    private static final Set<String> VALID_STATUSES = Set.of("Active", "Blocked", "Expired");

    private int cardID;
    private int customerID;
    private String cardNumberMasked;
    private String status = "Active";

    public Card() {
    }

    public Card(int cardID, int customerID, String cardNumberMasked, String status) {
        setCardID(cardID);
        setCustomerID(customerID);
        setCardNumberMasked(cardNumberMasked);
        setStatus(status);
    }

    public int getCardID() {
        return cardID;
    }

    public void setCardID(int cardID) {
        this.cardID = EntityValidator.requirePositiveId(cardID, "CardID");
    }

    public int getCustomerID() {
        return customerID;
    }

    public void setCustomerID(int customerID) {
        this.customerID = EntityValidator.requirePositiveId(customerID, "CustomerID");
    }

    public String getCardNumberMasked() {
        return cardNumberMasked;
    }

    public void setCardNumberMasked(String cardNumberMasked) {
        this.cardNumberMasked = EntityValidator.requireNonBlank(cardNumberMasked, "CardNumberMasked");
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = EntityValidator.requireAllowed(status, VALID_STATUSES, "Card Status");
    }

    @Override
    public String toString() {
        return "Card{id=" + cardID + ", customerID=" + customerID + ", number='" + cardNumberMasked + "', status='" + status + "'}";
    }
}
