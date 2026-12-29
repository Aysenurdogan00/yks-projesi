package com.example.deneme1.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "favorites")
public class Favorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Favorite() {
    }

    public Favorite(Long id, User user, Video video, LocalDateTime createdAt) {
        this.id = id;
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    // e-posta ve üyelik bilgisi herkese açık listelerde görünmesin
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "premiumUntil", "premium", "active"})
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Favoriye ekleyen öğrenci

    @ManyToOne
    @JoinColumn(name = "video_id", nullable = false)
    private Video video; // Favoriye eklenen video

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}