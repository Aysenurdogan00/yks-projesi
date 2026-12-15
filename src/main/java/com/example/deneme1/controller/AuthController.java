package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.User;
import com.example.deneme1.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private CurrentUser currentUser;

    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    // Kaba kuvvet koruması: e-posta başına [hatalı deneme sayısı, kilit bitiş zamanı (ms)]
    private final Map<String, long[]> fails = new ConcurrentHashMap<>();

    // POST: /api/auth/login  { "email": "...", "password": "..." }
    @PostMapping("/login")
    public User login(@RequestBody Map<String, String> body, HttpServletRequest request, HttpServletResponse response) {
        String email = body.get("email") == null ? "" : body.get("email").trim();
        String password = body.get("password");
        long[] f = fails.computeIfAbsent(email.toLowerCase(), k -> new long[2]);
        if (f[1] > System.currentTimeMillis())
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Çok fazla hatalı deneme. 5 dakika sonra tekrar dene.");

        User user;
        try {
            user = userService.login(email, password);   // şifre kontrolü service katmanında
        } catch (RuntimeException e) {
            if (++f[0] >= 5) { f[0] = 0; f[1] = System.currentTimeMillis() + 5 * 60 * 1000; }
            throw e;
        }
        f[0] = 0;

        request.getSession(true);
        request.changeSessionId();   // oturum sabitleme (session fixation) saldırısına karşı
        User.Role role = user.getRole() == null ? User.Role.STUDENT : user.getRole();
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
        SecurityContextHolder.setContext(ctx);
        contextRepository.saveContext(ctx, request, response);
        return user;
    }

    // GET: /api/auth/me (oturum açıksa kullanıcı, değilse 204)
    @GetMapping("/me")
    public ResponseEntity<User> me() {
        User u = currentUser.getOrNull();
        return u == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(u);
    }

    // POST: /api/auth/logout
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s != null) s.invalidate();
        SecurityContextHolder.clearContext();
        return "Çıkış yapıldı.";
    }
}
