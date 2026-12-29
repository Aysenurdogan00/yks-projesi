package com.example.deneme1.controller;

import com.example.deneme1.model.Payment;
import com.example.deneme1.model.PremiumPlan;
import com.example.deneme1.model.User;
import com.example.deneme1.service.CurrentUserService;
import com.example.deneme1.service.PremiumService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/premium")
public class PremiumController {

    @Autowired
    private PremiumService premiumService;

    @Autowired
    private CurrentUserService currentUser;

    public record CheckoutRequest(String plan) {
    }

    // GET: /api/premium/plans (Paketler - herkese açık)
    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (PremiumPlan p : PremiumPlan.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", p.name());
            m.put("label", p.getLabel());
            m.put("price", p.getPrice());
            m.put("days", p.getDays());
            list.add(m);
        }
        return list;
    }

    // GET: /api/premium/status (Giriş yapmış kullanıcının premium durumu)
    @GetMapping("/status")
    public Map<String, Object> status(HttpServletRequest request) {
        User u = currentUser.find(request).orElse(null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("premium", u != null && u.isPremium());
        m.put("premiumUntil", u == null ? null : u.getPremiumUntil());
        return m;
    }

    // POST: /api/premium/checkout  { "plan": "MONTHLY" }
    // iyzico ödeme formunu başlatır; frontend dönen paymentPageUrl adresine yönlendirir.
    @PostMapping("/checkout")
    public Map<String, Object> checkout(@RequestBody CheckoutRequest req, HttpServletRequest request) {
        User me = currentUser.require(request);

        PremiumPlan plan;
        try {
            plan = PremiumPlan.valueOf(String.valueOf(req.plan()));
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Geçersiz paket seçildi.");
        }

        PremiumService.CheckoutStart start = premiumService.startCheckout(me, plan, clientIp(request));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("checkoutFormContent", start.formContent());
        res.put("paymentPageUrl", start.paymentPageUrl());
        return res;
    }

    // POST: /api/premium/callback
    // Ödemeden sonra iyzico, kullanıcının tarayıcısını buraya "token" ile yönlendirir.
    // Oturuma güvenmeyiz (iyzico'dan gelen çapraz-site istek); kullanıcıyı token'dan buluruz.
    @PostMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String token) {
        String target;
        try {
            Payment p = premiumService.completeCheckout(token, true);
            if (p.getStatus() == Payment.Status.PAID) {
                target = "/premium.html?odeme=ok";
            } else {
                target = "/premium.html?odeme=hata&mesaj=" + URLEncoder.encode(String.valueOf(p.getFailureReason()), StandardCharsets.UTF_8);
            }
        } catch (RuntimeException e) {
            target = "/premium.html?odeme=hata&mesaj=" + URLEncoder.encode(String.valueOf(e.getMessage()), StandardCharsets.UTF_8);
        }
        return ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, target).build();
    }

    // POST: /api/premium/webhook (iyzico -> sunucu bildirimi; iyzico panelinde bu adres tanımlanır)
    // Ödeme yapıp sekmeyi kapatan kullanıcının premium'u da böylece kaçmaz.
    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(@RequestBody Map<String, Object> body,
                                          @RequestHeader(value = "X-IYZ-SIGNATURE-V3", required = false) String signature) {
        try {
            premiumService.handleWebhook(body, signature);
            return ResponseEntity.ok("OK");
        } catch (SecurityException e) {
            return ResponseEntity.badRequest().body("invalid signature");
        } catch (RuntimeException e) {
            return ResponseEntity.status(500).body("retry"); // iyzico daha sonra tekrar dener
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) ip = ip.split(",")[0].trim();
        else ip = request.getRemoteAddr();
        return (ip == null || ip.equals("0:0:0:0:0:0:0:1") || ip.equals("::1")) ? "127.0.0.1" : ip;
    }

    // GET: /api/premium/pending (Yarım kalan ödeme var mı? Yoksa boş obje döner)
    @GetMapping("/pending")
    public Map<String, Object> pending(HttpServletRequest request) {
        User me = currentUser.require(request);
        Payment p = premiumService.getPending(me.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        if (p != null) {
            m.put("plan", p.getPlan().name());
            m.put("label", p.getPlan().getLabel());
            m.put("amount", p.getAmount());
            m.put("createdAt", p.getCreatedAt());
        }
        return m;
    }

    // POST: /api/premium/pending/cancel (Yarım kalan ödemeden vazgeç)
    @PostMapping("/pending/cancel")
    public Map<String, String> cancelPending(HttpServletRequest request) {
        premiumService.cancelPending(currentUser.require(request).getId(), "Vazgeçildi");
        return Map.of("message", "Bekleyen ödeme iptal edildi.");
    }

    // POST: /api/premium/admin/grant/{userId}?days=30  (sadece ADMIN, AuthInterceptor kontrol eder)
    @PostMapping("/admin/grant/{userId}")
    public User adminGrant(@PathVariable Long userId, @RequestParam(defaultValue = "30") int days) {
        return premiumService.adminSetPremium(userId, Math.min(Math.max(days, 1), 3660));
    }

    // POST: /api/premium/admin/revoke/{userId}
    @PostMapping("/admin/revoke/{userId}")
    public User adminRevoke(@PathVariable Long userId) {
        return premiumService.adminSetPremium(userId, 0);
    }

    // POST: /api/premium/iptal (üyeliği süresi dolmadan iptal et)
    @PostMapping("/iptal")
    public Map<String, String> iptal(HttpServletRequest request) {
        User me = currentUser.require(request);
        return Map.of("message", premiumService.uyelikIptal(me.getId(), clientIp(request)));
    }

    // GET: /api/premium/history (Kullanıcının kendi ödeme geçmişi)
    @GetMapping("/history")
    public List<Payment> history(HttpServletRequest request) {
        User me = currentUser.require(request);
        return premiumService.getHistory(me.getId());
    }
}
