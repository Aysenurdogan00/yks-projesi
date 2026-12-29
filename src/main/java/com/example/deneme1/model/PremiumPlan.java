package com.example.deneme1.model;

import java.math.BigDecimal;

// Satışa sunulan premium paketler. Fiyatları buradan değiştirebilirsin.
public enum PremiumPlan {
    MONTHLY("Aylık Premium", new BigDecimal("99.90"), 30),
    YEARLY("Yıllık Premium", new BigDecimal("799.90"), 365);

    private final String label;
    private final BigDecimal price;
    private final int days;

    PremiumPlan(String label, BigDecimal price, int days) {
        this.label = label;
        this.price = price;
        this.days = days;
    }

    public String getLabel() { return label; }
    public BigDecimal getPrice() { return price; }
    public int getDays() { return days; }
}
