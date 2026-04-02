package com.baileybakery.legacy;

import com.opensymphony.xwork2.ActionSupport;

public class LegacyOrderAction extends ActionSupport {

    private String orderId;
    private String customerNote;
    private String deliveryAddress;

    @Override
    public String execute() {
        if (orderId == null || orderId.isEmpty()) {
            addActionError("Order ID is required");
            return ERROR;
        }
        return SUCCESS;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getCustomerNote() { return customerNote; }
    public void setCustomerNote(String customerNote) { this.customerNote = customerNote; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
}
