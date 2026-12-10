package com.example.MelodAI.repository;

import com.example.MelodAI.model.Processed_Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface Processed_Payment_Repository extends JpaRepository<Processed_Payment, Long> {
    @Modifying
    @Query(value = """
    INSERT INTO processed_payments (stripe_session_id, user_id, credits_granted, processed_at)
    VALUES (:sid, :uid, :credits, now())
    ON CONFLICT (stripe_session_id) DO NOTHING
    """, nativeQuery = true)

    int insertIfAbsent(@Param("sid") String sid, @Param("uid") Long uid, @Param("credits") int credits);
}
