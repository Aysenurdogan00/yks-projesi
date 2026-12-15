package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.Video;
import com.example.deneme1.service.VideoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    @Autowired
    private VideoService videoService;

    @Autowired
    private CurrentUser currentUser;

    // Videonun sahibi veya admin değilse işlem durdurulur
    private void requireOwnerOrAdmin(Long videoId) {
        currentUser.requireSelfOrAdmin(videoService.getVideo(videoId).getUploader().getId());
    }

    // POST: /api/videos/topic/{topicId} (Konu ID'si adresten, yükleyen kullanıcı oturumdan alınır)
    @PostMapping("/topic/{topicId}")
    public Video uploadVideo(@PathVariable Long topicId, @RequestBody Video video) {
        return videoService.uploadVideo(video, topicId, currentUser.get().getId());
    }

    @GetMapping
    public List<Video> getAllVideos() {
        return videoService.getAllVideos();
    }

    @GetMapping("/topic/{topicId}")
    public List<Video> getVideosByTopic(@PathVariable Long topicId) {
        return videoService.getVideosByTopic(topicId);
    }

    @GetMapping("/uploader/{uploaderId}")
    public List<Video> getVideosByUploader(@PathVariable Long uploaderId) {
        return videoService.getVideosByUploader(uploaderId);
    }

    // PUT: /api/videos/{id}?topicId=5 (topicId verilirse video yeni konuya taşınır; sadece yükleyen veya admin)
    @PutMapping("/{id}")
    public Video updateVideo(@PathVariable Long id, @RequestBody Video video, @RequestParam(required = false) Long topicId) {
        requireOwnerOrAdmin(id);
        return videoService.updateVideo(id, video, topicId);
    }

    // DELETE: /api/videos/{id} (Sadece yükleyen veya admin)
    @DeleteMapping("/{id}")
    public String deleteVideo(@PathVariable Long id) {
        requireOwnerOrAdmin(id);
        videoService.deleteVideo(id);
        return "Video başarıyla silindi.";
    }
}
