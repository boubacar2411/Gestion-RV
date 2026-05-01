package com.app.facturation.model;

import java.util.List;

public class InvoiceDto {
    private String format = "A4"; // A4 ou 80mm
    private String clientName;
    private String paymentMethod;
    private String invoiceDate;
    private List<ItemDto> items;

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(String invoiceDate) { this.invoiceDate = invoiceDate; }
    public List<ItemDto> getItems() { return items; }
    public void setItems(List<ItemDto> items) { this.items = items; }

    public static class ItemDto {
        private String designation;
        private Integer quantity;
        private Double unitPrice;
        private Category category;

        public String getDesignation() { return designation; }
        public void setDesignation(String designation) { this.designation = designation; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Double getUnitPrice() { return unitPrice; }
        public void setUnitPrice(Double unitPrice) { this.unitPrice = unitPrice; }
        public Category getCategory() { return category; }
        public void setCategory(Category category) { this.category = category; }
    }
}
