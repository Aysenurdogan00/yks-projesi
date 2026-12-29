package com.example.deneme1.controller;

import com.example.deneme1.model.Favorite;
import com.example.deneme1.model.User;
import com.example.deneme1.service.CurrentUserService;
import com.example.deneme1.service.VideoService;
import com.example.deneme1.service.FavoriteService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @Autowired
    private VideoService videoService;

    @Autowired
    private CurrentUserService currentUser;

    // Premium videonun linkini, izleme hakkı olmayana göstermeyen kopya üretir
    private Favorite protect(Favorite f, User viewer) {
        return new Favorite(f.getId(), f.getUser(), videoService.protect(f.getVideo(), viewer), f.getCreatedAt());
    }

    // POST: /api/favorites (Favorilere ekleme)
    @PostMapping
    public Favorite addFavorite(@RequestBody Favorite favorite, HttpServletRequest request) {
        favorite.setUser(currentUser.require(request)); // başkası adına favori eklenemez
        return protect(favoriteService.addFavorite(favorite), currentUser.find(request).orElse(null));
    }

    // GET: /api/favorites/user/{userId} (Öğrencinin favori videoları)
    @GetMapping("/user/{userId}")
    public List<Favorite> getFavoritesByUser(@PathVariable Long userId, HttpServletRequest request) {
        User viewer = currentUser.find(request).orElse(null);
        return favoriteService.getFavoritesByUser(userId).stream().map(f -> protect(f, viewer)).toList();
    }
}