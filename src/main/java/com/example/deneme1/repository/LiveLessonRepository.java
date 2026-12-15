package com.example.deneme1.repository;

import com.example.deneme1.model.LiveLesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LiveLessonRepository extends JpaRepository<LiveLesson, Long> {

    // Yaklaşan (veya yeni başlamış) canlı dersler, tarihe göre sıralı
    List<LiveLesson> findByStartTimeAfterOrderByStartTimeAsc(LocalDateTime time);

    // Ders silinirken kullanılır
    List<LiveLesson> findBySubjectId(Long subjectId);

    // Kullanıcı silinirken kullanılır
    void deleteByHostId(Long hostId);
}
