package com.baileybakery.model;

public class CustomOrderRequest {

    private Long recipeId;
    private double customPrice;
    private String customerName;
    private String specialInstructions;

    public CustomOrderRequest() {}

    public Long getRecipeId() { return recipeId; }
    public void setRecipeId(Long recipeId) { this.recipeId = recipeId; }

    public double getCustomPrice() { return customPrice; }
    public void setCustomPrice(double customPrice) { this.customPrice = customPrice; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getSpecialInstructions() { return specialInstructions; }
    public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
}
