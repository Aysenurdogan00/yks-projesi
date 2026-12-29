package com.example.deneme1.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Tablo adı eski "live_lessons" tablosuyla çakışmasın diye "canli_dersler"
@Entity
@Table(name = "canli_dersler")
public class CanliDers {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ogretmen_id")
    private User ogretmen;

    @Column(name = "baslik", nullable = false, length = 150)
    private String baslik;
    @Column(name = "aciklama", length = 1000)
    private String aciklama;
    @Column(name = "baglanti", nullable = false, length = 500)
    private String baglanti;
    @Column(name = "baslangic_zamani", nullable = false)
    private LocalDateTime baslangicZamani;
    @Column(name = "sure_dakika", nullable = false)
    private int sureDakika;
    @Column(name = "premium", nullable = false)
    private boolean premium;
    @Column(name = "baslatilma_zamani")
    private LocalDateTime baslatilmaZamani;
    @Column(name = "bitis_zamani")
    private LocalDateTime bitisZamani;

    public Long getId() { return id; }
    public User getOgretmen() { return ogretmen; }
    public void setOgretmen(User o) { ogretmen = o; }
    public String getBaslik() { return baslik; }
    public void setBaslik(String b) { baslik = b; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String a) { aciklama = a; }
    public String getBaglanti() { return baglanti; }
    public void setBaglanti(String b) { baglanti = b; }
    public LocalDateTime getBaslangicZamani() { return baslangicZamani; }
    public void setBaslangicZamani(LocalDateTime t) { baslangicZamani = t; }
    public int getSureDakika() { return sureDakika; }
    public void setSureDakika(int s) { sureDakika = s; }
    public boolean isPremium() { return premium; }
    public void setPremium(boolean p) { premium = p; }
    public LocalDateTime getBaslatilmaZamani() { return baslatilmaZamani; }
    public void setBaslatilmaZamani(LocalDateTime t) { baslatilmaZamani = t; }
    public LocalDateTime getBitisZamani() { return bitisZamani; }
    public void setBitisZamani(LocalDateTime t) { bitisZamani = t; }

    // Durum veri tabanında tutulmaz, zamanlardan hesaplanır
    public String getDurum() {
        if (bitisZamani != null) return "BITTI";
        LocalDateTime bas = baslatilmaZamani != null ? baslatilmaZamani : baslangicZamani;
        if (bas.plusMinutes(sureDakika).isBefore(LocalDateTime.now())) return "BITTI";
        return baslatilmaZamani != null ? "YAYINDA" : "PLANLANDI";
    }
}
