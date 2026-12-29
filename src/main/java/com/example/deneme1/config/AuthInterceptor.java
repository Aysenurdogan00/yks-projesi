package com.example.deneme1.config;

import com.example.deneme1.model.User;
import com.example.deneme1.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Tüm /api isteklerinde yetki kontrolü (oturum = HttpSession).
//  - Okuma (GET) çoğunlukla herkese açık: video listesi, konular...
//  - Yazma (POST/PUT/DELETE) için giriş şart.
//  - Yönetici uçları sadece ADMIN.
//  - Kullanıcıya özel uçlar (profil, favoriler) sadece kendisi veya ADMIN.
//  - Ders/konu ekleme-silme sadece ADMIN veya TEACHER.
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/users/register",
            "/api/auth/login",
            "/api/auth/logout",
            "/api/auth/forgot",
            "/api/auth/reset",
            "/api/premium/callback",   // iyzico kullanıcıyı buraya döndürür (oturumsuz, token ile doğrulanır)
            "/api/premium/webhook"     // iyzico sunucusu çağırır (imza + sorgu ile doğrulanır)
    );

    // /api/users/{id}, /api/users/profile/{id}, /api/users/deactivate/{id}, /api/favorites/user/{id}
    private static final Pattern USER_SPECIFIC =
            Pattern.compile("^/api/(?:users/(?:profile/|deactivate/)?|favorites/user/)(\\d+)$");

    @Autowired
    private CurrentUserService current;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        String path = req.getRequestURI();
        String method = req.getMethod();
        if (!path.startsWith("/api/") || PUBLIC_PATHS.contains(path)) return true;

        boolean write = !(method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS"));
        boolean adminPath = path.startsWith("/api/users/admin/") || path.startsWith("/api/premium/admin/") || (path.equals("/api/users") && !write);
        Matcher userMatch = USER_SPECIFIC.matcher(path);
        boolean userSpecific = userMatch.matches();

        User me = current.find(req).orElse(null);

        if (me == null) {
            if (write || adminPath || userSpecific) return deny(res, 401, "Bu işlem için giriş yapmalısınız.");
            return true;
        }
        boolean admin = me.getRole() == User.Role.ADMIN;

        if (adminPath && !admin) return deny(res, 403, "Bu işlem için yönetici olmalısınız.");

        if (userSpecific && !admin && Long.parseLong(userMatch.group(1)) != me.getId()) {
            return deny(res, 403, "Bu işlem için yetkiniz yok.");
        }

        boolean catalog = path.startsWith("/api/subjects") || path.startsWith("/api/topics");
        if (write && catalog && !admin && me.getRole() != User.Role.TEACHER) {
            return deny(res, 403, "Bu işlem için öğretmen veya yönetici olmalısınız.");
        }
        return true;
    }

    private boolean deny(HttpServletResponse res, int status, String message) throws Exception {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
        return false;
    }
}
