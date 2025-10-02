package com.example.bank_rest_demo.repository;

import com.example.bank_rest_demo.entity.Card;
import com.example.bank_rest_demo.entity.CardStatus;
import com.example.bank_rest_demo.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    Page<Card> findByOwner(User owner, Pageable pageable);
    Page<Card> findByOwnerAndStatus(User owner, CardStatus status, Pageable pageable);
    Optional<Card> findByIdAndOwner(Long id, User owner);
    boolean existsByEncryptedCardNumber(String encryptedCardNumber);
}
