package com.example.deneme1.service;

import com.example.deneme1.model.Topic;
import com.example.deneme1.model.User;
import com.example.deneme1.model.Video;
import com.example.deneme1.repository.CommentRepository;
import com.example.deneme1.repository.FavoriteRepository;
import com.example.deneme1.repository.TopicRepository;
import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class VideoService {

    // Sadece YouTube bağlantılarına izin verilir
    private static final Pattern YT = Pattern.compile(
            "^https://(www\\.|m\\.)?(youtube\\.com/(watch\\?v=|embed/|shorts/)|youtu\\.be/)[\\w-]{11}([&?#/].*)?$");

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    // Başlık ve açıklama kuralları
    private void validateText(Video v) {
        if (v.getTitle() == null || v.getTitle().isBlank() || v.getTitle().length() > 150)
            throw new RuntimeException("Başlık 1-150 karakter olmalı!");
        if (v.getDescription() != null && v.getDescription().length() > 2000)
            throw new RuntimeException("Açıklama en fazla 2000 karakter olabilir!");
    }

    private Topic findTopic(Long topicId) {
        return topicRepository.findById(topicId)
                .orElseThrow(() -> new RuntimeException("Konu bulunamadı! Konu olmadan video eklenemez."));
    }

    // Video yükleme: konu ve yükleyen kullanıcı ID ile alınır, burada bulunup videoya bağlanır
    public Video uploadVideo(Video video, Long topicId, Long uploaderId) {
        validateText(video);
        if (video.getVideoUrl() == null || !YT.matcher(video.getVideoUrl().trim()).matches())
            throw new RuntimeException("Sadece YouTube bağlantısı eklenebilir!");
        Topic topic = findTopic(topicId);
        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));

        video.setId(null);
        video.setVideoUrl(video.getVideoUrl().trim());
        video.setTopic(topic);          // ilişki 1: video -> konu
        video.setUploader(uploader);    // ilişki 2: video -> yükleyen kullanıcı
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

    public Video getVideo(Long id) {
        return videoRepository.findById(id).orElseThrow(() -> new RuntimeException("Video bulunamadı!"));
    }

    // Video güncelleme: başlık, açıklama ve (istenirse) yeni konunun ID'si
    public Video updateVideo(Long id, Video updatedVideo, Long topicId) {
        Video video = getVideo(id);
        validateText(updatedVideo);
        video.setTitle(updatedVideo.getTitle());
        video.setDescription(updatedVideo.getDescription());
        if (topicId != null) {
            video.setTopic(findTopic(topicId));
        }
        return videoRepository.save(video);
    }

    // Video silme: önce yorumlar, sonra favoriler, en son video
    @Transactional
    public void deleteVideo(Long id) {
        commentRepository.deleteByVideoId(id);
        favoriteRepository.deleteByVideoId(id);
        videoRepository.deleteById(id);
    }
}
