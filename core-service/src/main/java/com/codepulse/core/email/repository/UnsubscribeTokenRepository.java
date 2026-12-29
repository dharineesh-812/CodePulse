package com.codepulse.core.email.repository;

import com.codepulse.core.email.entity.UnsubscribeToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UnsubscribeTokenRepository extends JpaRepository<UnsubscribeToken, UUID> {

    @Query("SELECT t FROM UnsubscribeToken t JOIN FETCH t.student WHERE t.tokenHash = :tokenHash")
    Optional<UnsubscribeToken> findByTokenHashWithStudent(@Param("tokenHash") String tokenHash);
}
