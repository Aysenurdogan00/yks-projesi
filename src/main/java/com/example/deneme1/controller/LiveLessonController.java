package com.example.deneme1.controller;

import com.example.deneme1.config.CurrentUser;
import com.example.deneme1.model.LiveLesson;
import com.example.deneme1.model.User;
import com.example.deneme1.service.LiveLessonService;
import com.example.deneme1.service.LiveSignalingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/live")
public class LiveLessonController {

    @Autowired
    private LiveLessonService liveLessonService;

    @Autowired
    private LiveSignalingService signaling;

    @Autowired
    private CurrentUser currentUser;

    private LiveLesson withState(LiveLesson l) {
        l.setLive(signaling.isLive(l.getId()));
        return l;
    }

    // GET: /api/live (Yaklaşan dersler + şu an canlı olanlar)
    @GetMapping
    public List<LiveLesson> getUpcoming() {
        return liveLessonService.getUpcomingLessons().stream().map(this::withState).toList();
    }

    @GetMapping("/{id}")
    public LiveLesson getOne(@PathVariable Long id) {
        return withState(liveLessonService.getLesson(id));
    }

    // POST: /api/live/subject/{subjectId} (Ders ID'si adresten, dersi veren kullanıcı oturumdan alınır)
    @PostMapping("/subject/{subjectId}")
    public LiveLesson createLesson(@PathVariable Long subjectId, @RequestBody LiveLesson lesson) {
        return liveLessonService.createLesson(lesson, subjectId, currentUser.get().getId());
    }

    // DELETE: /api/live/{id} (Sadece oluşturan veya admin)
    @DeleteMapping("/{id}")
    public String deleteLesson(@PathVariable Long id) {
        currentUser.requireSelfOrAdmin(liveLessonService.getLesson(id).getHost().getId());
        signaling.close(id);
        liveLessonService.deleteLesson(id);
        return "Canlı ders silindi.";
    }

    // POST: /api/live/{id}/start - Dersi sadece oluşturan başlatır; ders saatinden en fazla 15 dk önce
    @PostMapping("/{id}/start")
    public String start(@PathVariable Long id) {
        LiveLesson l = liveLessonService.getLesson(id);
        User me = currentUser.get();
        if (!me.getId().equals(l.getHost().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Dersi sadece oluşturan kişi başlatabilir.");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(l.getStartTime().minusMinutes(15)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dersi, ders saatinden en fazla 15 dakika önce başlatabilirsin.");
        if (now.isAfter(l.getStartTime().plusHours(6)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bu dersin süresi dolmuş.");
        signaling.open(id, me.getId());
        return "Canlı yayın başladı.";
    }

    // POST: /api/live/{id}/end
    @PostMapping("/{id}/end")
    public String end(@PathVariable Long id) {
        currentUser.requireSelfOrAdmin(liveLessonService.getLesson(id).getHost().getId());
        signaling.close(id);
        return "Canlı yayın bitti.";
    }

    // POST: /api/live/{id}/join { "peer": "..." } - izleyici derse katılır
    @PostMapping("/{id}/join")
    public String join(@PathVariable Long id, @RequestBody Map<String, String> body) {
        signaling.join(id, body.get("peer"), currentUser.get().getId());
        return "Katıldın.";
    }

    @PostMapping("/{id}/leave")
    public String leave(@PathVariable Long id, @RequestBody Map<String, String> body) {
        signaling.leave(id, body.get("peer"), currentUser.get().getId());
        return "Ayrıldın.";
    }

    // POST: /api/live/{id}/signal { peer, to, type, data } - WebRTC bağlantı mesajları
    @PostMapping("/{id}/signal")
    public String signal(@PathVariable Long id, @RequestBody Map<String, String> b) {
        signaling.send(id, currentUser.get().getId(), b.get("peer"), b.get("to"), b.get("type"), b.get("data"));
        return "ok";
    }

    // GET: /api/live/{id}/poll?peer=host|<izleyici kimliği> - bekleyen mesajları alır
    @GetMapping("/{id}/poll")
    public LiveSignalingService.PollResult poll(@PathVariable Long id, @RequestParam String peer) {
        return signaling.poll(id, currentUser.get().getId(), peer);
    }
}
