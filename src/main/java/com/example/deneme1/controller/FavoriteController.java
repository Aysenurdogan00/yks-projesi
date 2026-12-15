package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.Favorite;
import com.example.deneme1.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @Autowired
    private CurrentUser currentUser;

    // POST: /api/favorites/video/{videoId} (Video ID'si adresten, kullanıcı oturumdan alınır)
    @PostMapping("/video/{videoId}")
    public Favorite addFavorite(@PathVariable Long videoId) {
        return favoriteService.addFavorite(currentUser.get().getId(), videoId);
    }

    // GET: /api/favorites/user/{userId} (Sadece kendi favorileri)
    @GetMapping("/user/{userId}")
    public List<Favorite> getFavoritesByUser(@PathVariable Long userId) {
        currentUser.requireSelfOrAdmin(userId);
        return favoriteService.getFavoritesByUser(userId);
    }

    // DELETE: /api/favorites/user/{userId}/video/{videoId} (Favoriden çıkarma)
    @DeleteMapping("/user/{userId}/video/{videoId}")
    public String removeFavorite(@PathVariable Long userId, @PathVariable Long videoId) {
        currentUser.requireSelfOrAdmin(userId);
        favoriteService.removeFavorite(userId, videoId);
        return "Favorilerden çıkarıldı.";
    }
}
