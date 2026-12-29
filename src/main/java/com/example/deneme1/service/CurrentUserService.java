package com.example.deneme1.service;

import com.example.deneme1.model.User;
import com.example.deneme1.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

// "Şu an isteği yapan kullanıcı kim?" sorusunu sunucu tarafındaki oturumdan (HttpSession) cevaplar.
// Premium kontrolü tarayıcıdan gelen bir id'ye DEĞİL, buna güvenir; böylece kimse başkası gibi davranamaz.
@Service
public class CurrentUserService {

    public static final String SESSION_KEY = "userId";

    @Autowired
    private UserRepository userRepository;

    public Optional<User> find(HttpServletRequest request) {
        HttpSession session = request.getSession(false); // yoksa yeni oturum açma
        if (session == null) return Optional.empty();
        Object id = session.getAttribute(SESSION_KEY);
        if (!(id instanceof Long userId)) return Optional.empty();
        return userRepository.findById(userId).filter(User::isActive);
    }

    public User require(HttpServletRequest request) {
        return find(request).orElseThrow(() -> new RuntimeException("Bu işlem için giriş yapmalısınız."));
    }
}
