package com.example.deneme1.repository;

import com.example.deneme1.model.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByCheckoutToken(String checkoutToken);

    List<Payment> findByUserIdAndStatus(Long userId, Payment.Status status);

    // callback ile webhook aynı anda gelirse süre iki kez eklenmesin diye satırı kilitler
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.checkoutToken = :token")
    Optional<Payment> findForUpdateByCheckoutToken(@Param("token") String token);

    // Kullanıcının ödeme geçmişi (en yeni en üstte)
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
}
