package com.example.deneme1.service;

import com.example.deneme1.model.Subject;
import com.example.deneme1.model.Topic;
import com.example.deneme1.model.Video;
import com.example.deneme1.repository.SubjectRepository;
import com.example.deneme1.repository.TopicRepository;
import com.example.deneme1.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TopicService {

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private VideoService videoService;

    // Yeni konu ekleme (Örn: Türev): ders ID ile alınır, burada bulunup konuya bağlanır
    public Topic addTopic(Topic topic, Long subjectId) {
        if (topic.getName() == null || topic.getName().isBlank() || topic.getName().length() > 100)
            throw new RuntimeException("Konu adı 1-100 karakter olmalı!");
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Ders bulunamadı! Ders olmadan konu eklenemez."));

        topic.setId(null);
        topic.setName(topic.getName().trim());
        topic.setSubject(subject);   // ilişki: konu -> ders
        return topicRepository.save(topic);
    }

    // Seçilen derse ait tüm konuları getirme
    public List<Topic> getTopicsBySubject(Long subjectId) {
        return topicRepository.findBySubjectId(subjectId);
    }

    // Konu silme: önce konudaki tüm videolar (yorum + favorileriyle) silinir
    @Transactional
    public void deleteTopic(Long id) {
        for (Video v : videoRepository.findByTopicId(id)) {
            videoService.deleteVideo(v.getId());
        }
        topicRepository.deleteById(id);
    }
}
