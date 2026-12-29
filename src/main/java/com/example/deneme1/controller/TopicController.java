package com.example.deneme1.controller;

import com.example.deneme1.model.Topic;
import com.example.deneme1.service.TopicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    @Autowired
    private TopicService topicService;

    // POST: /api/topics (Konu ekleme)
    @PostMapping
    public Topic addTopic(@RequestBody Topic topic) {
        return topicService.addTopic(topic);
    }

    // GET: /api/topics/subject/{subjectId} (Derse ait konular)
    @GetMapping("/subject/{subjectId}")
    public List<Topic> getTopicsBySubject(@PathVariable Long subjectId) {
        return topicService.getTopicsBySubject(subjectId);
    }
}