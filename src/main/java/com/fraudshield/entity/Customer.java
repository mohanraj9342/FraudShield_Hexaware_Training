package com.fraudshield.entity;

/**
 * Represents a Meridian Pay customer.
 */
public class Customer {
    private int customerID;
    private String firstName;
    private String lastName;
    private String email;

    public Customer() {
    }

    public Customer(int customerID, String firstName, String lastName, String email) {
        setCustomerID(customerID);
        setFirstName(firstName);
        setLastName(lastName);
        setEmail(email);
    }

    public int getCustomerID() {
        return customerID;
    }

    public void setCustomerID(int customerID) {
        this.customerID = EntityValidator.requirePositiveId(customerID, "CustomerID");
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = EntityValidator.requireNonBlank(firstName, "FirstName");
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = EntityValidator.requireNonBlank(lastName, "LastName");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = EntityValidator.requireEmail(email);
    }

    @Override
    public String toString() {
        return "Customer{id=" + customerID + ", name='" + firstName + " " + lastName + "', email='" + email + "'}";
    }
}
