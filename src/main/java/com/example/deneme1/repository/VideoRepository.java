package com.example.deneme1.repository;

import com.example.deneme1.model.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VideoRepository extends JpaRepository<Video, Long> {

    // Konuya göre videoları getirmek için (Örn: Türev konusundaki tüm videolar)
    List<Video> findByTopicId(Long topicId);

    // Belirli bir kullanıcının (öğrenci/hoca) yüklediği videoları getirmek için
    List<Video> findByUploaderId(Long uploaderId);
}