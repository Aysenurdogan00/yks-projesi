package com.example.deneme1.controller;

import com.example.deneme1.model.User;
import com.example.deneme1.model.Video;
import com.example.deneme1.service.CurrentUserService;
import com.example.deneme1.service.VideoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    @Autowired
    private VideoService videoService;

    @Autowired
    private CurrentUserService currentUser;

    @PostMapping
    public Video uploadVideo(@RequestBody Video video, HttpServletRequest request) {
        User viewer = currentUser.find(request).orElse(null);
        // Sadece öğretmen / yönetici premium içerik yükleyebilir
        boolean canMakePremium = viewer != null
                && (viewer.getRole() == User.Role.TEACHER || viewer.getRole() == User.Role.ADMIN);
        if (!canMakePremium) video.setPremium(false);
        video.setUploader(viewer); // yükleyen kişi tarayıcıdan gelen bilgiye göre değil, oturuma göre belirlenir
        return videoService.protect(videoService.uploadVideo(video), viewer);
    }

    @GetMapping
    public List<Video> getAllVideos(HttpServletRequest request) {
        return videoService.protect(videoService.getAllVideos(), currentUser.find(request).orElse(null));
    }

    @GetMapping("/topic/{topicId}")
    public List<Video> getVideosByTopic(@PathVariable Long topicId, HttpServletRequest request) {
        return videoService.protect(videoService.getVideosByTopic(topicId), currentUser.find(request).orElse(null));
    }

    @GetMapping("/uploader/{uploaderId}")
    public List<Video> getVideosByUploader(@PathVariable Long uploaderId, HttpServletRequest request) {
        return videoService.protect(videoService.getVideosByUploader(uploaderId), currentUser.find(request).orElse(null));
    }

    // PUT: /api/videos/{id} (Video Güncelleme)
    @PutMapping("/{id}")
    public Video updateVideo(@PathVariable Long id, @RequestBody Video video, HttpServletRequest request) {
        User me = currentUser.require(request);
        requireOwnerOrAdmin(id, me);
        return videoService.protect(videoService.updateVideo(id, video), me);
    }

    private void requireOwnerOrAdmin(Long videoId, User me) {
        Video v = videoService.getById(videoId);
        boolean owner = v.getUploader() != null && v.getUploader().getId().equals(me.getId());
        if (!owner && me.getRole() != User.Role.ADMIN) {
            throw new RuntimeException("Bu videoyu değiştirme yetkiniz yok.");
        }
    }

    // DELETE: /api/videos/{id} (Video Silme)
    @DeleteMapping("/{id}")
    public String deleteVideo(@PathVariable Long id, HttpServletRequest request) {
        requireOwnerOrAdmin(id, currentUser.require(request));
        videoService.deleteVideo(id);
        return "Video başarıyla silindi.";
    }
}