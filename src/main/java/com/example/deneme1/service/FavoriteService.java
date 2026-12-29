package com.example.deneme1.service;

import com.example.deneme1.model.Favorite;
import com.example.deneme1.repository.FavoriteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteRepository favoriteRepository;

    // Videoyu favorilere ekleme
    public Favorite addFavorite(Favorite favorite) {
        Long userId = favorite.getUser().getId();
        Long videoId = favorite.getVideo().getId();

        if (favoriteRepository.existsByUserIdAndVideoId(userId, videoId)) {
            throw new RuntimeException("Bu video zaten favorilerinizde var!");
        }
        return favoriteRepository.save(favorite);
    }

    // Öğrencinin favori videolarını getirme
    public List<Favorite> getFavoritesByUser(Long userId) {
        return favoriteRepository.findByUserId(userId);
    }
}