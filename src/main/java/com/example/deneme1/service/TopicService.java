package com.example.deneme1.service;

import com.example.deneme1.model.Topic;
import com.example.deneme1.repository.TopicRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TopicService {

    @Autowired
    private TopicRepository topicRepository;

    // Yeni konu ekleme (Örn: Türev)
    public Topic addTopic(Topic topic) {
        return topicRepository.save(topic);
    }

    // Seçilen derse ait tüm konuları getirme
    public List<Topic> getTopicsBySubject(Long subjectId) {
        return topicRepository.findBySubjectId(subjectId);
    }
}