package com.example.deneme1.service;

import com.example.deneme1.model.Comment;
import com.example.deneme1.repository.CommentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    // Yorum / Soru ekleme
    public Comment addComment(Comment comment) {
        return commentRepository.save(comment);
    }

    // Videoya yapılan tüm yorumları getirme
    public List<Comment> getCommentsByVideo(Long videoId) {
        return commentRepository.findByVideoId(videoId);
    }
}