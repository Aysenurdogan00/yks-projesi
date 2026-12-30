package com.example.deneme1.config;

import com.example.deneme1.model.CanliDers;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.CanliDersRepository;
import com.example.deneme1.repository.UserRepository;
import com.example.deneme1.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// Canlı ders "sinyalleşme" sunucusu: cihazları birbiriyle tanıştırır.
// Görüntü ve ses cihazlar arasında doğrudan (WebRTC) akar.
@Configuration
@EnableWebSocket
public class DersSocket extends TextWebSocketHandler implements WebSocketConfigurer {
    @Autowired private CanliDersRepository dersler;
    @Autowired private UserRepository kullanicilar;

    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, WebSocketSession> oturumlar = new ConcurrentHashMap<>();

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry kayit) {
        kayit.addHandler(this, "/ws/ders").addInterceptors(new HttpSessionHandshakeInterceptor());
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession s) throws IOException {
        s.setTextMessageSizeLimit(64 * 1024);
        Long dersId = dersNo(s);
        Object kId = s.getAttributes().get(CurrentUserService.SESSION_KEY);
        User u = kId instanceof Long id ? kullanicilar.findById(id).filter(User::isActive).orElse(null) : null;
        CanliDers d = dersId == null ? null : dersler.findById(dersId).orElse(null);
        boolean izin = u != null && d != null && (u.getRole() == User.Role.ADMIN
                || d.getOgretmen().getId().equals(u.getId())
                || (d.getDurum().equals("YAYINDA") && (!d.isPremium() || u.isPremium())));
        if (!izin) { s.close(CloseStatus.POLICY_VIOLATION); return; }

        s.getAttributes().put("ders", dersId);
        WebSocketSession guvenli = new ConcurrentWebSocketSessionDecorator(s, 5000, 256 * 1024);
        List<String> digerleri = oturumlar.values().stream()
                .filter(o -> dersId.equals(o.getAttributes().get("ders"))).map(WebSocketSession::getId).toList();
        oturumlar.put(s.getId(), guvenli);
        gonder(guvenli, Map.of("tip", "liste", "kisiler", digerleri));
    }

    @Override
    protected void handleTextMessage(WebSocketSession s, TextMessage mesaj) throws IOException {
        Map<?, ?> m = json.readValue(mesaj.getPayload(), Map.class);
        WebSocketSession hedef = oturumlar.get(String.valueOf(m.get("kime")));
        // Mesaj yalnızca aynı dersteki birine iletilir
        if (hedef != null && Objects.equals(hedef.getAttributes().get("ders"), s.getAttributes().get("ders"))) {
            gonder(hedef, Map.of("tip", "sinyal", "kimden", s.getId(), "veri", m.get("veri")));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus durum) {
        if (oturumlar.remove(s.getId()) == null) return;
        for (WebSocketSession o : oturumlar.values()) {
            if (Objects.equals(o.getAttributes().get("ders"), s.getAttributes().get("ders"))) {
                try { gonder(o, Map.of("tip", "ayrildi", "kimden", s.getId())); } catch (IOException ignored) {}
            }
        }
    }

    private void gonder(WebSocketSession s, Object veri) throws IOException {
        s.sendMessage(new TextMessage(json.writeValueAsString(veri)));
    }

    private Long dersNo(WebSocketSession s) {
        try { return Long.valueOf(s.getUri().getQuery().replace("id=", "")); }
        catch (Exception e) { return null; }
    }
}
