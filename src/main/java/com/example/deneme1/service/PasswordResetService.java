package com.example.deneme1.service;

import com.example.deneme1.model.PasswordResetToken;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.PasswordResetTokenRepository;
import com.example.deneme1.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final int MIN_PASSWORD = 6;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // SMTP ayarlı değilse (spring.mail.host yok) bu bean oluşmaz, null gelir
    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.base-url:http://localhost:8081}")
    private String appBaseUrl;

    @Value("${app.mail.from:}")
    private String mailFrom;

    // Kayıtlı olsun olmasın dışarıya aynı cevap verilir (hangi e-postaların üye olduğu sızmasın)
    public void requestReset(String email) {
        if (email == null || email.isBlank()) return;
        Optional<User> found = userRepository.findByEmail(email.trim());
        if (found.isEmpty() || !found.get().isActive()) return;
        User user = found.get();

        // Aynı kullanıcıya 1 dakikada birden fazla e-posta gitmesin
        Optional<PasswordResetToken> last = tokenRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId());
        if (last.isPresent() && last.get().getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(1))) return;

        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken t = new PasswordResetToken();
        t.setUser(user);
        t.setTokenHash(sha256(raw));
        t.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        tokenRepository.save(t);

        String link = appBaseUrl + "/sifre-sifirla.html?reset=" + raw;
        String to = user.getEmail();
        // E-posta gönderimi yavaş olabilir; cevabı bekletmesin (ayrıca e-posta var/yok süre farkı da oluşmaz)
        CompletableFuture.runAsync(() -> sendMail(to, link));
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (newPassword == null || newPassword.length() < MIN_PASSWORD) {
            throw new RuntimeException("Şifre en az " + MIN_PASSWORD + " karakter olmalı.");
        }
        String invalid = "Bağlantı geçersiz veya süresi dolmuş. Lütfen yeniden şifre sıfırlama isteyin.";
        if (rawToken == null || rawToken.isBlank()) throw new RuntimeException(invalid);

        PasswordResetToken t = tokenRepository.findByTokenHash(sha256(rawToken.trim()))
                .orElseThrow(() -> new RuntimeException(invalid));
        if (t.getUsedAt() != null || t.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException(invalid);
        }

        User user = t.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        t.setUsedAt(LocalDateTime.now()); // tek kullanımlık
        tokenRepository.save(t);
    }

    private void sendMail(String to, String link) {
        if (mailSender == null) {
            // Geliştirme kolaylığı: SMTP yoksa bağlantıyı konsola yaz. CANLIDA SMTP mutlaka ayarlanmalı.
            log.warn("E-posta ayarlı değil (SPRING_MAIL_HOST). Şifre sıfırlama bağlantısı [{}]: {}", to, link);
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            if (!mailFrom.isBlank()) m.setFrom(mailFrom);
            m.setTo(to);
            m.setSubject("YKS Video · Şifre sıfırlama");
            m.setText("Merhaba,\n\nŞifreni sıfırlamak için aşağıdaki bağlantıya tıkla (30 dakika geçerli, tek kullanımlık):\n\n"
                    + link + "\n\nBu isteği sen yapmadıysan bu e-postayı görmezden gelebilirsin, şifren değişmez.\n\nYKS Video");
            mailSender.send(m);
        } catch (Exception e) {
            log.error("Şifre sıfırlama e-postası gönderilemedi: {}", e.getMessage());
        }
    }

    private static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
