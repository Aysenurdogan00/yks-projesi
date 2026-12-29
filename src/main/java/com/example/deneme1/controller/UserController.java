package com.example.deneme1.controller;

import com.example.deneme1.model.User;
import com.example.deneme1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    // POST: /api/users/register (Kayıt Olma)
    @PostMapping("/register")
    public User registerUser(@RequestBody User user) {
        return userService.registerUser(user);
    }

    // PUT: /api/users/profile/{userId} (Kullanıcının kendi profilini güncellemesi)
    @PutMapping("/profile/{userId}")
    public User updateProfile(@PathVariable Long userId, @RequestBody User user) {
        return userService.updateProfile(userId, user);
    }

    // PUT: /api/users/deactivate/{userId} (Kullanıcının hesabını kapatması)
    @PutMapping("/deactivate/{userId}")
    public String deactivateAccount(@PathVariable Long userId) {
        userService.deactivateAccount(userId);
        return "Hesabınız başarıyla kapatıldı.";
    }


    // --- ADMIN PANELİ ENDPOINT'LERİ ---

    // GET: /api/users (Tüm kullanıcıları listeleme - Admin Paneli için)
    @GetMapping
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    // GET: /api/users/{id} (Tek kullanıcı detayı)
    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    // PUT: /api/users/admin/update/{id} (Admin'in kullanıcıyı düzenlemesi)
    @PutMapping("/admin/update/{id}")
    public User adminUpdateUser(@PathVariable Long id, @RequestBody User user) {
        return userService.adminUpdateUser(id, user);
    }

    // DELETE: /api/users/admin/delete/{id} (Admin'in kullanıcıyı silmesi)
    @DeleteMapping("/admin/delete/{id}")
    public String deleteUserByAdmin(@PathVariable Long id) {
        userService.deleteUserByAdmin(id);
        return "Kullanıcı admin tarafından sistemden silindi.";
    }
}