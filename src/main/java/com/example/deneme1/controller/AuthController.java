package com.example.deneme1.controller;

import com.example.deneme1.config.RateLimiter;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.service.CurrentUserService;
import com.example.deneme1.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CurrentUserService currentUser;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private RateLimiter limiter;

    private static final long FIFTEEN_MIN = 15 * 60 * 1000L;
    private static final long ONE_HOUR = 60 * 60 * 1000L;

    // POST: /api/auth/login  { "email": "...", "password": "..." }
    @PostMapping("/login")
    public User login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String email = body.get("email") == null ? "" : body.get("email").trim().toLowerCase();
        String key = "login:" + RateLimiter.clientIp(request) + ":" + email;
        if (limiter.blocked(key, 5, FIFTEEN_MIN)) {
            throw new RuntimeException("Çok fazla hatalı deneme. 15 dakika sonra tekrar deneyin.");
        }
        User user = userRepository.findByEmail(body.get("email")).orElse(null);
        String password = body.get("password");
        if (user == null || password == null || !passwordEncoder.matches(password, user.getPassword())) {
            limiter.fail(key, FIFTEEN_MIN);
            throw new RuntimeException("E-posta veya şifre hatalı!");
        }
        limiter.clear(key);
        if (!user.isActive()) {
            throw new RuntimeException("Bu hesap kapatılmış.");
        }
        // Giriş yapan kullanıcıyı sunucu tarafındaki oturuma yaz (premium kontrolleri buna güvenir)
        HttpSession session = request.getSession(true);
        request.changeSessionId(); // oturum sabitleme (session fixation) saldırısına karşı
        session.setAttribute(CurrentUserService.SESSION_KEY, user.getId());
        return user;
    }

    // POST: /api/auth/forgot  { "email": "..." }  (Şifre sıfırlama bağlantısı iste)
    @PostMapping("/forgot")
    public Map<String, String> forgot(@RequestBody Map<String, String> body, HttpServletRequest request) {
        if (!limiter.allow("forgot:" + RateLimiter.clientIp(request), 5, ONE_HOUR)) {
            throw new RuntimeException("Çok fazla istek gönderdiniz. Lütfen daha sonra tekrar deneyin.");
        }
        passwordResetService.requestReset(body.get("email"));
        return Map.of("message", "Bu e-posta adresi kayıtlıysa şifre sıfırlama bağlantısı gönderildi.");
    }

    // POST: /api/auth/reset  { "token": "...", "password": "..." }
    @PostMapping("/reset")
    public Map<String, String> reset(@RequestBody Map<String, String> body, HttpServletRequest request) {
        if (!limiter.allow("reset:" + RateLimiter.clientIp(request), 10, ONE_HOUR)) {
            throw new RuntimeException("Çok fazla deneme. Lütfen daha sonra tekrar deneyin.");
        }
        passwordResetService.resetPassword(body.get("token"), body.get("password"));
        return Map.of("message", "Şifren güncellendi. Yeni şifrenle giriş yapabilirsin.");
    }

    // GET: /api/auth/me (Oturum hâlâ geçerli mi? Güncel kullanıcı bilgisi + premium durumu)
    @GetMapping("/me")
    public User me(HttpServletRequest request) {
        return currentUser.find(request)
                .orElseThrow(() -> new RuntimeException("Oturum bulunamadı."));
    }

    // POST: /api/auth/logout
    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Map.of("message", "Çıkış yapıldı.");
    }
}
