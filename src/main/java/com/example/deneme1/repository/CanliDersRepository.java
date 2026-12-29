package com.example.deneme1.repository;

import com.example.deneme1.model.CanliDers;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CanliDersRepository extends JpaRepository<CanliDers, Long> {
    List<CanliDers> findAllByOrderByBaslangicZamaniDesc();
}
