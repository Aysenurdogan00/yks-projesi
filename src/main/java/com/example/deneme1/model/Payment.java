package com.example.deneme1.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Her ödeme denemesi (başarılı veya başarısız) burada kayıt altına alınır.
// DİKKAT: Kart numarasının tamamı / CVC ASLA saklanmaz, sadece son 4 hane.
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR) // MySQL'in katı enum türü yerine normal metin sütunu
    @Column(nullable = false, length = 20)
    private PremiumPlan plan;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(unique = true)
    private String checkoutToken;   // iyzico ödeme formu token'ı (geri dönüşte ödemeyi bununla buluruz)

    private String providerRef;     // iyzico'daki paymentId
    private String cardLast4;       // Kartın son 4 hanesi
    private String failureReason;   // Başarısızsa sebebi

    private LocalDateTime createdAt;

    @Column(name = "odeme_zamani")
    private LocalDateTime odemeZamani;   // ödemenin onaylandığı an (iade süresi buradan sayılır)
    @Column(name = "iade_zamani")
    private LocalDateTime iadeZamani;    // doluysa iade edilmiştir

    public LocalDateTime getOdemeZamani() { return odemeZamani; }
    public void setOdemeZamani(LocalDateTime t) { odemeZamani = t; }
    public LocalDateTime getIadeZamani() { return iadeZamani; }
    public void setIadeZamani(LocalDateTime t) { iadeZamani = t; }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum Status {
        PENDING,   // iyzico ödeme sayfasına yönlendirildi, sonuç bekleniyor
        PAID,
        CANCELED,  // kullanıcı vazgeçti veya süre doldu
        FAILED
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public PremiumPlan getPlan() { return plan; }
    public void setPlan(PremiumPlan plan) { this.plan = plan; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getCheckoutToken() { return checkoutToken; }
    public void setCheckoutToken(String checkoutToken) { this.checkoutToken = checkoutToken; }
    public String getProviderRef() { return providerRef; }
    public void setProviderRef(String providerRef) { this.providerRef = providerRef; }
    public String getCardLast4() { return cardLast4; }
    public void setCardLast4(String cardLast4) { this.cardLast4 = cardLast4; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
