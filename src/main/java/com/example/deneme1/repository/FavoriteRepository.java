package com.example.deneme1.repository;

import com.example.deneme1.model.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    // Öğrencinin favoriye eklediği tüm videoları getirmek için
    List<Favorite> findByUserId(Long userId);

    // Öğrenci bu videoyu daha önce favoriye eklemiş mi kontrolü
    boolean existsByUserIdAndVideoId(Long userId, Long videoId);

    // Silme işlemleri için
    void deleteByVideoId(Long videoId);
    void deleteByUserId(Long userId);
    void deleteByUserIdAndVideoId(Long userId, Long videoId);
}
