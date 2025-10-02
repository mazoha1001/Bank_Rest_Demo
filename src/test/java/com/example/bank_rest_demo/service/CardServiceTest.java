package com.example.bank_rest_demo.service;

import com.example.bank_rest_demo.dto.CardDto;
import com.example.bank_rest_demo.dto.CreateCardRequest;
import com.example.bank_rest_demo.entity.Card;
import com.example.bank_rest_demo.entity.CardStatus;
import com.example.bank_rest_demo.entity.Role;
import com.example.bank_rest_demo.entity.User;
import com.example.bank_rest_demo.exception.InvalidOperationException;
import com.example.bank_rest_demo.exception.ResourceNotFoundException;
import com.example.bank_rest_demo.repository.CardRepository;
import com.example.bank_rest_demo.repository.UserRepository;
import com.example.bank_rest_demo.util.EncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionUtil encryptionUtil;

    @InjectMocks
    private CardService cardService;

    private User testUser;
    private Card testCard;

    @BeforeEach
    void setUp() {
        Set<Role> roles = new HashSet<>();
        roles.add(Role.USER);

        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .password("password")
                .email("test@example.com")
                .fullName("Test User")
                .roles(roles)
                .enabled(true)
                .build();

        testCard = Card.builder()
                .id(1L)
                .encryptedCardNumber("encrypted123")
                .owner(testUser)
                .expiryDate(LocalDate.now().plusYears(2))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .build();
    }

    @Test
    void testCreateCard_Success() {
        CreateCardRequest request = new CreateCardRequest();
        request.setCardNumber("1234567890123456");
        request.setOwnerUsername("testuser");
        request.setExpiryDate(LocalDate.now().plusYears(2));
        request.setInitialBalance(new BigDecimal("500.00"));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(encryptionUtil.encrypt(anyString())).thenReturn("encrypted123");
        when(cardRepository.existsByEncryptedCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(encryptionUtil.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardDto result = cardService.createCard(request);

        assertNotNull(result);
        assertEquals(testCard.getId(), result.getId());
        verify(cardRepository, times(1)).save(any(Card.class));
    }

    @Test
    void testCreateCard_UserNotFound() {
        CreateCardRequest request = new CreateCardRequest();
        request.setCardNumber("1234567890123456");
        request.setOwnerUsername("nonexistent");
        request.setExpiryDate(LocalDate.now().plusYears(2));

        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> cardService.createCard(request));
        verify(cardRepository, never()).save(any(Card.class));
    }

    @Test
    void testCreateCard_ExpiredDate() {
        CreateCardRequest request = new CreateCardRequest();
        request.setCardNumber("1234567890123456");
        request.setOwnerUsername("testuser");
        request.setExpiryDate(LocalDate.now().minusDays(1));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(encryptionUtil.encrypt(anyString())).thenReturn("encrypted123");
        when(cardRepository.existsByEncryptedCardNumber(anyString())).thenReturn(false);

        assertThrows(InvalidOperationException.class, () -> cardService.createCard(request));
    }

    @Test
    void testBlockCard_Success() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndOwner(1L, testUser)).thenReturn(Optional.of(testCard));
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(encryptionUtil.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardDto result = cardService.blockCard(1L, "testuser");

        assertNotNull(result);
        verify(cardRepository, times(1)).save(any(Card.class));
    }

    @Test
    void testBlockCard_AlreadyBlocked() {
        testCard.setStatus(CardStatus.BLOCKED);

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndOwner(1L, testUser)).thenReturn(Optional.of(testCard));

        assertThrows(InvalidOperationException.class, () -> cardService.blockCard(1L, "testuser"));
    }

    @Test
    void testDeleteCard_WithPositiveBalance() {
        testCard.setBalance(new BigDecimal("100.00"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThrows(InvalidOperationException.class, () -> cardService.deleteCard(1L));
        verify(cardRepository, never()).delete(any(Card.class));
    }

    @Test
    void testDeleteCard_Success() {
        testCard.setBalance(BigDecimal.ZERO);

        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        doNothing().when(cardRepository).delete(testCard);

        cardService.deleteCard(1L);

        verify(cardRepository, times(1)).delete(testCard);
    }
}
