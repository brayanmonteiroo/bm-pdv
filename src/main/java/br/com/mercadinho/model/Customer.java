package br.com.mercadinho.model;

import java.time.LocalDateTime;

public class Customer {

    private Integer id;
    private String name;
    private String phone;
    private LocalDateTime createdAt;

    public Customer() {
    }

    public Customer(Integer id, String name, String phone, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.phone = phone;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        if (phone == null || phone.isBlank()) {
            return name;
        }
        return name + " (" + phone + ")";
    }
}
