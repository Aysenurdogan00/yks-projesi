package com.example.deneme1.repository;

import com.example.deneme1.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Email adresine göre kullanıcı aramak için (Giriş işlemleri için gerekli)
    Optional<User> findByEmail(String email);

    // Email'in daha önce alınıp alınmadığını kontrol etmek için
    boolean existsByEmail(String email);
}