package br.com.mercadinho.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Product {

    private Integer id;
    private String name;
    private String sku;
    private BigDecimal price;
    private int quantity;
    private String category;
    private String unit;
    private int minQuantity;
    private LocalDateTime createdAt;

    public Product() {
    }

    public Product(
            Integer id,
            String name,
            String sku,
            BigDecimal price,
            int quantity,
            String category,
            String unit,
            int minQuantity,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.name = name;
        this.sku = sku;
        this.price = price;
        this.quantity = quantity;
        this.category = category;
        this.unit = unit;
        this.minQuantity = minQuantity;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public int getMinQuantity() {
        return minQuantity;
    }

    public void setMinQuantity(int minQuantity) {
        this.minQuantity = minQuantity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isLowStock() {
        return quantity <= minQuantity;
    }
}
