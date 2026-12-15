package com.example.deneme1.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

// WebRTC için "sinyalleşme": öğretmen (host) ile izleyiciler arasında offer/answer/candidate mesajlarını taşır.
// Video sunucudan geçmez; tarayıcılar birbirine doğrudan bağlanır.
@Service
public class LiveSignalingService {

    public record Signal(String from, String type, String data) {}

    public record PollResult(boolean live, List<Signal> signals) {}

    private static final int MAX_VIEWERS = 10;
    private static final long HOST_TIMEOUT_MS = 30_000;

    private static final class Room {
        final Long hostUserId;
        volatile long hostSeen = System.currentTimeMillis();
        final Map<String, Long> peers = new ConcurrentHashMap<>();                  // izleyici kimliği -> kullanıcı id
        final Map<String, Deque<Signal>> inbox = new ConcurrentHashMap<>();         // "host" veya izleyici -> bekleyen mesajlar

        Room(Long hostUserId) {
            this.hostUserId = hostUserId;
        }
    }

    private final Map<Long, Room> rooms = new ConcurrentHashMap<>();

    public void open(Long lessonId, Long hostUserId) {
        rooms.put(lessonId, new Room(hostUserId));
    }

    public void close(Long lessonId) {
        rooms.remove(lessonId);
    }

    // Yayın açık ve host son 30 sn içinde haber verdiyse ders "canlı"dır
    public boolean isLive(Long lessonId) {
        Room r = rooms.get(lessonId);
        return r != null && System.currentTimeMillis() - r.hostSeen < HOST_TIMEOUT_MS;
    }

    private Room liveRoom(Long lessonId) {
        Room r = rooms.get(lessonId);
        if (r == null || !isLive(lessonId)) throw new RuntimeException("Ders şu an canlı değil!");
        return r;
    }

    private void push(Room r, String to, Signal s) {
        Deque<Signal> d = r.inbox.computeIfAbsent(to, k -> new ConcurrentLinkedDeque<>());
        if (d.size() > 300) d.pollFirst();
        d.add(s);
    }

    public void join(Long lessonId, String peer, Long userId) {
        Room r = liveRoom(lessonId);
        if (peer == null || !peer.matches("[A-Za-z0-9_-]{8,64}") || peer.equals("host"))
            throw new RuntimeException("Geçersiz katılımcı kimliği!");
        if (!r.peers.containsKey(peer) && r.peers.size() >= MAX_VIEWERS)
            throw new RuntimeException("Ders dolu (en fazla " + MAX_VIEWERS + " izleyici)!");
        Long old = r.peers.putIfAbsent(peer, userId);
        if (old != null && !old.equals(userId)) throw new RuntimeException("Geçersiz katılımcı kimliği!");
        push(r, "host", new Signal(peer, "join", ""));
    }

    public void leave(Long lessonId, String peer, Long userId) {
        Room r = rooms.get(lessonId);
        if (r == null || peer == null || !userId.equals(r.peers.get(peer))) return;
        r.peers.remove(peer);
        r.inbox.remove(peer);
        push(r, "host", new Signal(peer, "leave", ""));
    }

    // Host -> izleyici veya izleyici -> host. Gönderen kimliği sunucuda doğrulanır.
    public void send(Long lessonId, Long userId, String peer, String to, String type, String data) {
        Room r = liveRoom(lessonId);
        if (!Set.of("offer", "answer", "candidate").contains(type)) throw new RuntimeException("Geçersiz sinyal türü!");
        if (data == null || data.length() > 20000) throw new RuntimeException("Sinyal verisi geçersiz!");
        if (userId.equals(r.hostUserId)) {
            if (to == null || !r.peers.containsKey(to)) throw new RuntimeException("Katılımcı bulunamadı!");
            push(r, to, new Signal("host", type, data));
        } else {
            if (peer == null || !userId.equals(r.peers.get(peer)) || !"host".equals(to)) throw new RuntimeException("Yetkisiz sinyal!");
            push(r, "host", new Signal(peer, type, data));
        }
    }

    public PollResult poll(Long lessonId, Long userId, String peer) {
        Room r = rooms.get(lessonId);
        if (r == null) return new PollResult(false, List.of());
        if ("host".equals(peer)) {
            if (!userId.equals(r.hostUserId)) throw new RuntimeException("Yetkisiz!");
            r.hostSeen = System.currentTimeMillis();
        } else if (peer == null || !userId.equals(r.peers.get(peer))) {
            if (!isLive(lessonId)) return new PollResult(false, List.of());
            throw new RuntimeException("Yetkisiz!");
        }
        if (!isLive(lessonId)) return new PollResult(false, List.of());
        List<Signal> out = new ArrayList<>();
        Deque<Signal> d = r.inbox.get(peer);
        Signal s;
        while (d != null && (s = d.pollFirst()) != null) out.add(s);
        return new PollResult(true, out);
    }
}
