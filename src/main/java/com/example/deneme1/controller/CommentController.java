package com.example.deneme1.controller;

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
    private com.example.deneme1.service.CurrentUserService currentUser;

    // POST: /api/comments (Yorum yapma)
    @PostMapping
    public Comment addComment(@RequestBody Comment comment, jakarta.servlet.http.HttpServletRequest request) {
        comment.setUser(currentUser.require(request)); // başkası adına yorum yazılamaz
        return commentService.addComment(comment);
    }

    // GET: /api/comments/video/{videoId} (Videodaki tüm yorumlar)
    @GetMapping("/video/{videoId}")
    public List<Comment> getCommentsByVideo(@PathVariable Long videoId) {
        return commentService.getCommentsByVideo(videoId);
    }
}