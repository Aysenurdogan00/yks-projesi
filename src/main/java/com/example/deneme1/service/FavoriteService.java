package com.example.deneme1.service;

import com.example.deneme1.model.Favorite;
import com.example.deneme1.model.User;
import com.example.deneme1.model.Video;
import com.example.deneme1.repository.FavoriteRepository;
import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UserRepository userRepository;

    // Videoyu favorilere ekleme: kullanıcı ve video ID ile alınır
    public Favorite addFavorite(Long userId, Long videoId) {
        if (favoriteRepository.existsByUserIdAndVideoId(userId, videoId)) {
            throw new RuntimeException("Bu video zaten favorilerinizde var!");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video bulunamadı!"));

        Favorite favorite = new Favorite();
        favorite.setUser(user);     // ilişki 1: favori -> kullanıcı
        favorite.setVideo(video);   // ilişki 2: favori -> video
        return favoriteRepository.save(favorite);
    }

    // Öğrencinin favori videolarını getirme
    public List<Favorite> getFavoritesByUser(Long userId) {
        return favoriteRepository.findByUserId(userId);
    }

    // Favoriden çıkarma
    @Transactional
    public void removeFavorite(Long userId, Long videoId) {
        favoriteRepository.deleteByUserIdAndVideoId(userId, videoId);
    }
}
