package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface CardRepository extends JpaRepository<Card, UUID>, JpaSpecificationExecutor<Card> {

    Page<Card> findByOwnerId(UUID ownerId, Pageable pageable);

    @Query("SELECT c FROM Card c WHERE c.owner.id = :userId " +
            "AND (:status IS NULL OR c.status = :status)")
    Page<Card> findByOwnerIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") CardStatus status,
            Pageable pageable
    );

    List<Card> findByOwnerId(UUID ownerId);

    boolean existsByCardNumber(String cardNumber);
}