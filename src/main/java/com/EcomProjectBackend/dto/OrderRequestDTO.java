package com.EcomProjectBackend.dto;

import java.util.List;

public class OrderRequestDTO {
    private Long customerId; // optional
    private String sessionId; // optional
    private ShippingInfoDTO shipping;
    private List<OrderItemDTO> items;
    private Double discountPercent;
    private Double gstPercent;
    // getters & setters

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public ShippingInfoDTO getShipping() {
        return shipping;
    }

    public void setShipping(ShippingInfoDTO shipping) {
        this.shipping = shipping;
    }

    public List<OrderItemDTO> getItems() {
        return items;
    }

    public void setItems(List<OrderItemDTO> items) {
        this.items = items;
    }

    public Double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(Double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public Double getGstPercent() {
        return gstPercent;
    }

    public void setGstPercent(Double gstPercent) {
        this.gstPercent = gstPercent;
    }
}
