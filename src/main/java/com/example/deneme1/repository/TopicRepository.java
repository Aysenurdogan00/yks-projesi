package com.example.deneme1.repository;

import com.example.deneme1.model.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long> {

    // Belirli bir derse ait konuları getirmek için (Örn: Matematik dersinin konuları)
    List<Topic> findBySubjectId(Long subjectId);
}