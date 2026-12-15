package com.example.deneme1.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

// Hataları {"message": "..."} biçiminde döner; iç detaylar sadece konsol loguna yazılır
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static ResponseEntity<Map<String, String>> res(HttpStatusCode s, String m) {
        return ResponseEntity.status(s).body(Map.of("message", m));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
        return res(e.getStatusCode(), e.getReason() == null ? "Hata" : e.getReason());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integrity(DataIntegrityViolationException e) {
        log.error("Veri tabanı bütünlük hatası", e);
        return res(HttpStatus.BAD_REQUEST, "Bu kayıt başka kayıtlarla ilişkili olduğu için işlem yapılamadı.");
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> runtime(RuntimeException e) {
        log.error("İstek sırasında hata", e);
        boolean own = e.getClass() == RuntimeException.class && e.getMessage() != null;   // servislerin kendi mesajları
        return res(HttpStatus.BAD_REQUEST, own ? e.getMessage() : "Geçersiz istek.");
    }
}
