package com.example.deneme1.service;

import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.repository.SubjectRepository;
import com.example.deneme1.model.User;
import com.example.deneme1.model.Subject;
import com.example.deneme1.model.LiveLesson;
import com.example.deneme1.repository.LiveLessonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LiveLessonService {

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LiveLessonRepository liveLessonRepository;

    // Canlı ders oluşturma (iş kuralları burada kontrol edilir)
    public LiveLesson createLesson(LiveLesson lesson, Long subjectId, Long hostId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Ders bulunamadı! Bir ders seçmelisin."));
        User host = userRepository.findById(hostId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        lesson.setId(null);
        lesson.setSubject(subject);   // ilişki 1: canlı ders -> ders
        lesson.setHost(host);         // ilişki 2: canlı ders -> dersi veren kullanıcı
        if (lesson.getTitle() == null || lesson.getTitle().isBlank() || lesson.getTitle().length() > 150)
            throw new RuntimeException("Başlık 1-150 karakter olmalı!");
        if (lesson.getDescription() != null && lesson.getDescription().length() > 1000)
            throw new RuntimeException("Açıklama en fazla 1000 karakter olabilir!");
        if (lesson.getStartTime() == null || lesson.getStartTime().isBefore(LocalDateTime.now().minusMinutes(5)))
            throw new RuntimeException("Ders tarihi geçmişte olamaz!");
        String url = lesson.getMeetingUrl() == null ? "" : lesson.getMeetingUrl().trim();
        if (!url.isEmpty() && (!url.startsWith("https://") || url.length() > 500 || url.contains(" ")))
            throw new RuntimeException("Katılım bağlantısı https:// ile başlamalı!");
        lesson.setMeetingUrl(url);
        lesson.setTitle(lesson.getTitle().trim());
        return liveLessonRepository.save(lesson);
    }

    // Yaklaşan canlı dersler (başlayalı 2 saati geçmemiş olanlar dahil)
    public List<LiveLesson> getUpcomingLessons() {
        return liveLessonRepository.findByStartTimeAfterOrderByStartTimeAsc(LocalDateTime.now().minusHours(2));
    }

    public LiveLesson getLesson(Long id) {
        return liveLessonRepository.findById(id).orElseThrow(() -> new RuntimeException("Canlı ders bulunamadı!"));
    }

    public void deleteLesson(Long id) {
        liveLessonRepository.deleteById(id);
    }
}
