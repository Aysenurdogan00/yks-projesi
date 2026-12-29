package com.example.deneme1.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Comment() {
    }

    public Comment(Long id, String content, User user, Video video, LocalDateTime createdAt) {
        this.id = id;
        this.content = content;
        this.user = user;
        this.video = video;
        this.createdAt = createdAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Video getVideo() {
        return video;
    }

    public void setVideo(Video video) {
        this.video = video;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content; // Yorum / Soru metni

    // e-posta ve üyelik bilgisi herkese açık listelerde görünmesin
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "premiumUntil", "premium", "active"})
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Yorumu yapan öğrenci/hoca

    // Cevapta dönmez (premium videonun linki sızmasın), ama POST isteğinde okunur
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @ManyToOne
    @JoinColumn(name = "video_id", nullable = false)
    private Video video; // Yorumun yapıldığı video

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}