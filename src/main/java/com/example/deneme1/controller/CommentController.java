package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.Comment;
import com.example.deneme1.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private CurrentUser currentUser;

    // POST: /api/comments/video/{videoId} (Video ID'si adresten, yorum yazan kullanıcı oturumdan alınır)
    @PostMapping("/video/{videoId}")
    public Comment addComment(@PathVariable Long videoId, @RequestBody Comment comment) {
        return commentService.addComment(comment, videoId, currentUser.get().getId());
    }

    // GET: /api/comments/video/{videoId}
    @GetMapping("/video/{videoId}")
    public List<Comment> getCommentsByVideo(@PathVariable Long videoId) {
        return commentService.getCommentsByVideo(videoId);
    }

    // DELETE: /api/comments/{id} (Sadece yorum sahibi veya admin)
    @DeleteMapping("/{id}")
    public String deleteComment(@PathVariable Long id) {
        currentUser.requireSelfOrAdmin(commentService.getComment(id).getUser().getId());
        commentService.deleteComment(id);
        return "Yorum silindi.";
    }
}
