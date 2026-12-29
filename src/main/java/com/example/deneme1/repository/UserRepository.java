package com.example.deneme1.repository;

import com.example.deneme1.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Aynı anda iki iptal isteği gelirse iade iki kez yapılmasın
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    Optional<User> findForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    // Email adresine göre kullanıcı aramak için (Giriş işlemleri için gerekli)
    Optional<User> findByEmail(String email);

    // Email'in daha önce alınıp alınmadığını kontrol etmek için
    boolean existsByEmail(String email);
}