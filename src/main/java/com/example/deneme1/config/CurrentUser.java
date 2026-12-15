package com.example.deneme1.config;

import com.example.deneme1.model.User;
import com.example.deneme1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Oturum açmış kullanıcıyı SUNUCU tarafında bulur; istemciden gelen id'lere güvenilmez
@Component
public class CurrentUser {

    @Autowired
    private UserService userService;

    public User getOrNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || a instanceof AnonymousAuthenticationToken || !a.isAuthenticated()) return null;
        return userService.findActiveByEmail(a.getName());
    }

    public User get() {
        User u = getOrNull();
        if (u == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Önce giriş yapmalısın.");
        return u;
    }

    public boolean isAdmin(User u) {
        return u.getRole() == User.Role.ADMIN;
    }

    public void requireSelfOrAdmin(Long ownerId) {
        User u = get();
        if (!isAdmin(u) && !u.getId().equals(ownerId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bu işlem için yetkin yok.");
    }
}
