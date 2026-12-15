package com.example.deneme1.service;

import com.example.deneme1.model.Comment;
import com.example.deneme1.model.User;
import com.example.deneme1.model.Video;
import com.example.deneme1.repository.CommentRepository;
import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UserRepository userRepository;

    // Yorum / soru ekleme: video ve kullanıcı ID ile alınır, burada bulunup yoruma bağlanır
    public Comment addComment(Comment comment, Long videoId, Long userId) {
        String text = comment.getContent() == null ? "" : comment.getContent().trim();
        if (text.isEmpty() || text.length() > 1000) throw new RuntimeException("Yorum 1-1000 karakter olmalı!");
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video bulunamadı! Video olmadan yorum yapılamaz."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        comment.setId(null);
        comment.setContent(text);
        comment.setVideo(video);   // ilişki 1: yorum -> video
        comment.setUser(user);     // ilişki 2: yorum -> yazan kullanıcı
        return commentRepository.save(comment);
    }

    // Videoya yapılan tüm yorumları getirme
    public List<Comment> getCommentsByVideo(Long videoId) {
        return commentRepository.findByVideoId(videoId);
    }

    public Comment getComment(Long id) {
        return commentRepository.findById(id).orElseThrow(() -> new RuntimeException("Yorum bulunamadı!"));
    }

    // Yorum silme
    public void deleteComment(Long id) {
        commentRepository.deleteById(id);
    }
}
