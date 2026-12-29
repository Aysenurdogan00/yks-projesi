package com.example.deneme1.service;

import com.example.deneme1.model.User;
import com.example.deneme1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Kayıt olma (Öğrenci / Hoca) - Şifre BCrypt ile hash'lenerek saklanır
    public User registerUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Bu email adresi zaten kullanımda!");
        }
        if (user.getPassword() == null || user.getPassword().length() < 6) {
            throw new RuntimeException("Şifre en az 6 karakter olmalı.");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setPremiumUntil(null); // premium sadece ödeme ile açılır
        // Kendi kendine kayıtta sadece öğrenci/öğretmen olunabilir; ADMIN yetkisi veri tabanından verilir
        if (user.getRole() != User.Role.TEACHER) user.setRole(User.Role.STUDENT);
        user.setActive(true);
        return userRepository.save(user);
    }

    // --- KULLANICI KENDİ HESAP İŞLEMLERİ ---

    // Profil Bilgilerini Güncelleme (İsim, Şifre)
    public User updateProfile(Long userId, User updatedUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        user.setName(updatedUser.getName());
        if (updatedUser.getPassword() != null && !updatedUser.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(updatedUser.getPassword()));
        }
        return userRepository.save(user);
    }

    // Kullanıcının Kendi Hesabını Kapatması (Deaktive etme)
    public void deactivateAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        user.setActive(false);
        userRepository.save(user);
    }

    // --- ADMIN PANELİ İŞLEMLERİ ---

    // Tüm kullanıcıları listele (Admin)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // ID ile kullanıcı detayı getirme
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
    }

    // Admin tarafından kullanıcı bilgilerini ve rolünü güncelleme
    public User adminUpdateUser(Long id, User updatedUser) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        user.setName(updatedUser.getName());
        user.setEmail(updatedUser.getEmail());
        user.setRole(updatedUser.getRole());
        user.setActive(updatedUser.isActive());

        return userRepository.save(user);
    }

    // Admin tarafından kullanıcıyı veri tabanından tamamen silme
    public void deleteUserByAdmin(Long id) {
        userRepository.deleteById(id);
    }
}