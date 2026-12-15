package com.example.deneme1.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "videos")
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Video(Long id, String title, String description, String videoUrl, User uploader, Topic topic, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.videoUrl = videoUrl;
        this.uploader = uploader;
        this.topic = topic;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Video() {
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }

    public User getUploader() {
        return uploader;
    }

    public void setUploader(User uploader) {
        this.uploader = uploader;
    }

    public Topic getTopic() {
        return topic;
    }

    public void setTopic(Topic topic) {
        this.topic = topic;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String videoUrl; // Yüklenen videonun bağlantısı veya dosya yolu

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "active", "createdAt"})
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User uploader; // Videoyu yükleyen kullanıcı (Öğrenci veya Hoca)

    @ManyToOne
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic; // Videonun ait olduğu konu

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}