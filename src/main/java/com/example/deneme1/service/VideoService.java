package com.example.deneme1.service;

import com.example.deneme1.model.User;
import com.example.deneme1.model.Video;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class VideoService {

    @Autowired
    private VideoRepository videoRepository;

    // Premium videoyu izleme hakkı: premium üye, videoyu yükleyen kişi veya yönetici.
    // Hakkı yoksa videoUrl'si BOŞ bir kopya döner (başlık/açıklama teaser olarak görünür).
    // Orijinal nesneye dokunulmaz, böylece yanlışlıkla veri tabanına yazılmaz.
    public Video protect(Video v, User viewer) {
        if (v == null || !v.isPremium()) return v;
        boolean allowed = viewer != null && (viewer.isPremium()
                || viewer.getRole() == User.Role.ADMIN
                || (v.getUploader() != null && Objects.equals(v.getUploader().getId(), viewer.getId())));
        if (allowed) return v;
        Video locked = new Video(v.getId(), v.getTitle(), v.getDescription(), null,
                v.getUploader(), v.getTopic(), v.getCreatedAt());
        locked.setPremium(true);
        return locked;
    }

    public List<Video> protect(List<Video> list, User viewer) {
        return list.stream().map(v -> protect(v, viewer)).toList();
    }

    public Video getById(Long id) {
        return videoRepository.findById(id).orElseThrow(() -> new RuntimeException("Video bulunamadı!"));
    }

    public Video uploadVideo(Video video) {
        return videoRepository.save(video);
    }

    public List<Video> getAllVideos() {
        return videoRepository.findAll();
    }

    public List<Video> getVideosByTopic(Long topicId) {
        return videoRepository.findByTopicId(topicId);
    }

    public List<Video> getVideosByUploader(Long uploaderId) {
        return videoRepository.findByUploaderId(uploaderId);
    }

    // Video Güncelleme (Başlık, açıklama veya konu değiştirme)
    public Video updateVideo(Long id, Video updatedVideo) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Video bulunamadı!"));

        video.setTitle(updatedVideo.getTitle());
        video.setDescription(updatedVideo.getDescription());
        if (updatedVideo.getTopic() != null) {
            video.setTopic(updatedVideo.getTopic());
        }

        return videoRepository.save(video);
    }

    // Video Silme
    public void deleteVideo(Long id) {
        videoRepository.deleteById(id);
    }
}