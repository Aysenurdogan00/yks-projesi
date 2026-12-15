package com.example.deneme1.service;

import com.example.deneme1.repository.LiveLessonRepository;
import com.example.deneme1.model.LiveLesson;
import com.example.deneme1.model.Topic;
import com.example.deneme1.service.TopicService;
import com.example.deneme1.repository.TopicRepository;
import org.springframework.transaction.annotation.Transactional;
import com.example.deneme1.model.Subject;
import com.example.deneme1.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubjectService {

    @Autowired
    private LiveLessonRepository liveLessonRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private TopicService topicService;

    @Autowired
    private SubjectRepository subjectRepository;

    // Ekleme
    public Subject addSubject(Subject subject) {
        return subjectRepository.save(subject);
    }

    // Listeleme
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    // Güncelleme
    public Subject updateSubject(Long id, Subject updatedSubject) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ders bulunamadı!"));
        subject.setName(updatedSubject.getName());
        return subjectRepository.save(subject);
    }

    // Silme
    @Transactional
    public void deleteSubject(Long id) {
        for (LiveLesson l : liveLessonRepository.findBySubjectId(id)) {
            l.setSubject(null);
        }
        for (Topic t : topicRepository.findBySubjectId(id)) {
            topicService.deleteTopic(t.getId());
        }
        subjectRepository.deleteById(id);
    }
}