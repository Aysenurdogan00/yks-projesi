package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.User;
import com.example.deneme1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    @Autowired
    private UserService userService;

    @Autowired
    private CurrentUser currentUser;

    private static ResponseStatusException bad(String m) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
    }

    private static void checkName(String n) {
        if (n == null || n.isBlank() || n.length() > 50) throw bad("Ad 1-50 karakter olmalı.");
    }

    private static void checkPassword(String p) {
        if (p == null || p.length() < 6 || p.length() > 72) throw bad("Şifre 6-72 karakter olmalı.");
    }

    // POST: /api/users/register (Kayıt Olma) - rol sadece STUDENT veya TEACHER olabilir
    @PostMapping("/register")
    public User registerUser(@RequestBody User user) {
        checkName(user.getName());
        checkPassword(user.getPassword());
        if (user.getEmail() == null || user.getEmail().length() > 100 || !EMAIL.matcher(user.getEmail().trim()).matches())
            throw bad("Geçerli bir e-posta gir.");
        user.setId(null);
        user.setName(user.getName().trim());
        user.setEmail(user.getEmail().trim());
        user.setRole(user.getRole() == User.Role.TEACHER ? User.Role.TEACHER : User.Role.STUDENT);
        user.setActive(true);
        return userService.registerUser(user);
    }

    // PUT: /api/users/profile/{userId} (Sadece kendi profili)
    @PutMapping("/profile/{userId}")
    public User updateProfile(@PathVariable Long userId, @RequestBody User user) {
        currentUser.requireSelfOrAdmin(userId);
        checkName(user.getName());
        if (user.getPassword() != null && !user.getPassword().isEmpty()) checkPassword(user.getPassword());
        return userService.updateProfile(userId, user);
    }

    // PUT: /api/users/deactivate/{userId} (Sadece kendi hesabı)
    @PutMapping("/deactivate/{userId}")
    public String deactivateAccount(@PathVariable Long userId) {
        currentUser.requireSelfOrAdmin(userId);
        userService.deactivateAccount(userId);
        return "Hesabınız başarıyla kapatıldı.";
    }

    // --- ADMIN PANELİ ENDPOINT'LERİ (SecurityConfig'te sadece ADMIN) ---
    @GetMapping
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        currentUser.requireSelfOrAdmin(id);
        return userService.getUserById(id);
    }

    @PutMapping("/admin/update/{id}")
    public User adminUpdateUser(@PathVariable Long id, @RequestBody User user) {
        checkName(user.getName());
        if (currentUser.get().getId().equals(id) && (user.getRole() != User.Role.ADMIN || !Boolean.TRUE.equals(user.isActive())))
            throw bad("Kendi yönetici yetkini veya hesabını kapatamazsın.");
        return userService.adminUpdateUser(id, user);
    }

    @DeleteMapping("/admin/delete/{id}")
    public String deleteUserByAdmin(@PathVariable Long id) {
        if (currentUser.get().getId().equals(id)) throw bad("Kendi hesabını silemezsin.");
        userService.deleteUserByAdmin(id);
        return "Kullanıcı admin tarafından sistemden silindi.";
    }
}
