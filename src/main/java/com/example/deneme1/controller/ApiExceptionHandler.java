package com.example.deneme1.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Servislerdeki RuntimeException mesajlarını frontend'e {"message": "..."} olarak iletir
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integrity(DataIntegrityViolationException e) {
        log.error("Veri tabanı bütünlük hatası", e);
        return ResponseEntity.badRequest().body(Map.of("message",
                "Bu kayıt başka kayıtlarla ilişkili olduğu için işlem yapılamadı."));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> runtime(RuntimeException e) {
        log.error("İstek sırasında hata", e);
        String msg = e.getMessage() == null ? "Bir hata oluştu." : e.getMessage();
        return ResponseEntity.badRequest().body(Map.of("message", msg));
    }
}
