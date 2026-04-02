package com.baileybakery.model;

public class Receipt {

    private String orderId;
    private String customerEmail;
    private String cardLast4;
    private double total;

    public Receipt() {}

    public Receipt(String orderId, String customerEmail, String cardLast4, double total) {
        this.orderId = orderId;
        this.customerEmail = customerEmail;
        this.cardLast4 = cardLast4;
        this.total = total;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public String getCardLast4() { return cardLast4; }
    public void setCardLast4(String cardLast4) { this.cardLast4 = cardLast4; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
}
