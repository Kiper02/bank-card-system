package com.example.bankcards.repository;

import com.example.bankcards.entity.Token;
import com.example.bankcards.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TokenRepository extends JpaRepository<Token, UUID> {

    Optional<Token> findByAccessToken(String token);

    List<Token> findAllByOwnerAndValidTrue(User user);

    @Query("SELECT t FROM Token t WHERE t.owner.id = :userId AND t.valid = true")
    List<Token> findAllValidTokensByUser(UUID userId);
}