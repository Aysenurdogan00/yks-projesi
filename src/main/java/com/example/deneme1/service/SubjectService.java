package com.example.deneme1.service;

import com.example.deneme1.model.Subject;
import com.example.deneme1.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubjectService {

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
    public void deleteSubject(Long id) {
        subjectRepository.deleteById(id);
    }
}