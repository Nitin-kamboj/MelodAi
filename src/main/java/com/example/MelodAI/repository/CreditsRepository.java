package com.example.MelodAI.repository;

import com.example.MelodAI.model.Credits;
import com.example.MelodAI.model.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CreditsRepository extends JpaRepository <Credits, Long> {

    Optional<Credits> findById(Long userId);
    Optional<Credits> findByUser(Users user);

    @Modifying
    @Query("UPDATE Credits c SET c.credits = c.credits - 1 WHERE c.userId = :id AND c.credits > 0")
    int tryDeductOne(@Param("id") Long userId);

    @Modifying
    @Query("UPDATE Credits c SET c.credits = c.credits + :n WHERE c.userId = :id")
    int addCredits(@Param("id") Long userId, @Param("n") int n);
}
