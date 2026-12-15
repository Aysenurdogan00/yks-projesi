package com.example.deneme1.service;

import com.example.deneme1.repository.LiveLessonRepository;
import com.example.deneme1.model.Video;
import com.example.deneme1.service.VideoService;
import com.example.deneme1.repository.FavoriteRepository;
import com.example.deneme1.repository.CommentRepository;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.transaction.annotation.Transactional;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    @Autowired
    private LiveLessonRepository liveLessonRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private VideoService videoService;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Kayıt olma (Öğrenci / Hoca) - Şifre BCrypt ile hash'lenerek saklanır
    public User registerUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Bu email adresi zaten kullanımda!");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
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
    @Transactional
    public void deleteUserByAdmin(Long id) {
        for (Video v : videoRepository.findByUploaderId(id)) {
            videoService.deleteVideo(v.getId());
        }
        liveLessonRepository.deleteByHostId(id);
        commentRepository.deleteByUserId(id);
        favoriteRepository.deleteByUserId(id);
        userRepository.deleteById(id);
    }

    // Giriş kontrolü: e-posta ve şifre doğruysa kullanıcıyı döner
    public User login(String email, String password) {
        User user = userRepository.findByEmail(email == null ? "" : email.trim()).orElse(null);
        if (user == null || password == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("E-posta veya şifre hatalı!");
        }
        if (!user.isActive()) {
            throw new RuntimeException("Bu hesap kapatılmış.");
        }
        return user;
    }

    // Oturumdaki kullanıcıyı e-postayla bulur (yoksa veya hesap kapalıysa null)
    public User findActiveByEmail(String email) {
        return userRepository.findByEmail(email).filter(User::isActive).orElse(null);
    }
}
