package com.example.deneme1.repository;

import com.example.deneme1.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Bir videoya yapılan tüm yorumları getirmek için
    List<Comment> findByVideoId(Long videoId);

    // Silme işlemleri için
    void deleteByVideoId(Long videoId);
    void deleteByUserId(Long userId);
}
