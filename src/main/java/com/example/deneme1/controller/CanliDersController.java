package com.example.deneme1.controller;

import com.example.deneme1.model.CanliDers;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.CanliDersRepository;
import com.example.deneme1.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/canli-dersler")
public class CanliDersController {
    @Autowired private CanliDersRepository depo;
    @Autowired private CurrentUserService kullanici;

    public record DersIstegi(String baslik, String aciklama,
                             LocalDateTime baslangicZamani, int sureDakika, boolean premium) {}

    @GetMapping
    public List<Map<String, Object>> listele(HttpServletRequest istek) {
        User ben = kullanici.find(istek).orElse(null);
        return depo.findAllByOrderByBaslangicZamaniDesc().stream().map(d -> {
            boolean yonetebilir = yonetebilir(ben, d);
            boolean erisim = yonetebilir || (ben != null && (!d.isPremium() || ben.isPremium()));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("baslik", d.getBaslik());
            m.put("aciklama", d.getAciklama());
            m.put("ogretmen", d.getOgretmen().getName());
            m.put("baslangicZamani", d.getBaslangicZamani());
            m.put("sureDakika", d.getSureDakika());
            m.put("premium", d.isPremium());
            m.put("durum", d.getDurum());
            m.put("yonetebilir", yonetebilir);
            // Bağlantı yetkisi olmayana hiç gönderilmez
            m.put("baglanti", erisim && (yonetebilir || d.getDurum().equals("YAYINDA")) ? d.getBaglanti() : null);
            return m;
        }).toList();
    }

    @PostMapping
    public Map<String, Long> ekle(@RequestBody DersIstegi i, HttpServletRequest istek) {
        User ben = kullanici.require(istek);
        if (i.baslik() == null || i.baslik().isBlank() || i.sureDakika() < 1) {
            throw new RuntimeException("Başlık ve süre zorunlu.");
        }
        CanliDers d = new CanliDers();
        d.setOgretmen(ben);
        d.setBaslik(i.baslik().trim());
        d.setAciklama(i.aciklama());
        // Siteye gömülen yayın odası; adı tahmin edilemesin diye rastgele
        d.setBaglanti("https://vdo.ninja/?room=yks" + UUID.randomUUID().toString().replace("-", "").substring(0, 24) + "&webcam");
        // Tarih boşsa ders hemen başlar
        boolean hemen = i.baslangicZamani() == null;
        d.setBaslangicZamani(hemen ? LocalDateTime.now() : i.baslangicZamani());
        if (hemen) d.setBaslatilmaZamani(LocalDateTime.now());
        d.setSureDakika(i.sureDakika());
        d.setPremium(i.premium() && ben.getRole() != User.Role.STUDENT);
        return Map.of("id", depo.save(d).getId());
    }

    @PostMapping("/{id}/baslat")
    public void baslat(@PathVariable Long id, HttpServletRequest istek) {
        CanliDers d = bul(id, istek);
        d.setBaslatilmaZamani(LocalDateTime.now());
        d.setBitisZamani(null);
        depo.save(d);
    }

    @PostMapping("/{id}/bitir")
    public void bitir(@PathVariable Long id, HttpServletRequest istek) {
        CanliDers d = bul(id, istek);
        d.setBitisZamani(LocalDateTime.now());
        depo.save(d);
    }

    @DeleteMapping("/{id}")
    public void sil(@PathVariable Long id, HttpServletRequest istek) {
        depo.delete(bul(id, istek));
    }

    private boolean yonetebilir(User u, CanliDers d) {
        return u != null && (u.getRole() == User.Role.ADMIN || d.getOgretmen().getId().equals(u.getId()));
    }

    private CanliDers bul(Long id, HttpServletRequest istek) {
        User ben = kullanici.require(istek);
        CanliDers d = depo.findById(id).orElseThrow(() -> new RuntimeException("Ders bulunamadı."));
        if (!yonetebilir(ben, d)) throw new RuntimeException("Bu ders için yetkiniz yok.");
        return d;
    }
}
