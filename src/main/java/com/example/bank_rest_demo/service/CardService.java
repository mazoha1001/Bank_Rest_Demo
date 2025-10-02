package com.example.bank_rest_demo.service;

import com.example.bank_rest_demo.dto.CardDto;
import com.example.bank_rest_demo.dto.CreateCardRequest;
import com.example.bank_rest_demo.entity.Card;
import com.example.bank_rest_demo.entity.CardStatus;
import com.example.bank_rest_demo.entity.User;
import com.example.bank_rest_demo.exception.InvalidOperationException;
import com.example.bank_rest_demo.exception.ResourceNotFoundException;
import com.example.bank_rest_demo.repository.CardRepository;
import com.example.bank_rest_demo.repository.UserRepository;
import com.example.bank_rest_demo.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionUtil encryptionUtil;

    @Transactional
    public CardDto createCard(CreateCardRequest request) {
        User owner = userRepository.findByUsername(request.getOwnerUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getOwnerUsername()));

        String encryptedCardNumber = encryptionUtil.encrypt(request.getCardNumber());

        if (cardRepository.existsByEncryptedCardNumber(encryptedCardNumber)) {
            throw new InvalidOperationException("Card with this number already exists");
        }

        if (request.getExpiryDate().isBefore(LocalDate.now())) {
            throw new InvalidOperationException("Expiry date cannot be in the past");
        }

        Card card = Card.builder()
                .encryptedCardNumber(encryptedCardNumber)
                .owner(owner)
                .expiryDate(request.getExpiryDate())
                .status(CardStatus.ACTIVE)
                .balance(request.getInitialBalance() != null ? request.getInitialBalance() : BigDecimal.ZERO)
                .build();

        card = cardRepository.save(card);
        return mapToDto(card);
    }

    @Transactional(readOnly = true)
    public Page<CardDto> getUserCards(String username, CardStatus status, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Page<Card> cards;
        if (status != null) {
            cards = cardRepository.findByOwnerAndStatus(user, status, pageable);
        } else {
            cards = cardRepository.findByOwner(user, pageable);
        }

        return cards.map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public Page<CardDto> getAllCards(Pageable pageable) {
        return cardRepository.findAll(pageable).map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public CardDto getCardById(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Card card = cardRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found or access denied"));

        return mapToDto(card);
    }

    @Transactional
    public CardDto blockCard(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Card card = cardRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found or access denied"));

        if (card.getStatus() == CardStatus.BLOCKED) {
            throw new InvalidOperationException("Card is already blocked");
        }

        card.setStatus(CardStatus.BLOCKED);
        card = cardRepository.save(card);

        return mapToDto(card);
    }

    @Transactional
    public CardDto activateCard(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found"));

        if (card.getExpiryDate().isBefore(LocalDate.now())) {
            card.setStatus(CardStatus.EXPIRED);
            throw new InvalidOperationException("Cannot activate expired card");
        }

        card.setStatus(CardStatus.ACTIVE);
        card = cardRepository.save(card);

        return mapToDto(card);
    }

    @Transactional
    public CardDto blockCardByAdmin(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found"));

        card.setStatus(CardStatus.BLOCKED);
        card = cardRepository.save(card);

        return mapToDto(card);
    }

    @Transactional
    public void deleteCard(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found"));

        if (card.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new InvalidOperationException("Cannot delete card with positive balance");
        }

        cardRepository.delete(card);
    }

    private CardDto mapToDto(Card card) {
        return CardDto.builder()
                .id(card.getId())
                .maskedCardNumber(encryptionUtil.maskCardNumber(card.getEncryptedCardNumber()))
                .ownerUsername(card.getOwner().getUsername())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .createdAt(card.getCreatedAt())
                .updatedAt(card.getUpdatedAt())
                .build();
    }
}
