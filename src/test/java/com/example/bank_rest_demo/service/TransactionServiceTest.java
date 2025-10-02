package com.example.bank_rest_demo.service;

import com.example.bank_rest_demo.dto.TransactionDto;
import com.example.bank_rest_demo.dto.TransferRequest;
import com.example.bank_rest_demo.entity.Card;
import com.example.bank_rest_demo.entity.CardStatus;
import com.example.bank_rest_demo.entity.Transaction;
import com.example.bank_rest_demo.entity.User;
import com.example.bank_rest_demo.exception.InvalidOperationException;
import com.example.bank_rest_demo.exception.ResourceNotFoundException;
import com.example.bank_rest_demo.repository.CardRepository;
import com.example.bank_rest_demo.repository.TransactionRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionUtil encryptionUtil;

    @InjectMocks
    private TransactionService transactionService;

    private User testUser;
    private Card fromCard;
    private Card toCard;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        fromCard = Card.builder()
                .id(1L)
                .encryptedCardNumber("encrypted1")
                .owner(testUser)
                .expiryDate(LocalDate.now().plusYears(2))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .build();

        toCard = Card.builder()
                .id(2L)
                .encryptedCardNumber("encrypted2")
                .owner(testUser)
                .expiryDate(LocalDate.now().plusYears(2))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("500.00"))
                .build();
    }

    @Test
    void testTransfer_Success() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100.00"));
        request.setDescription("Test transfer");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));
        when(cardRepository.save(any(Card.class))).thenAnswer(i -> i.getArguments()[0]);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);
        when(encryptionUtil.maskCardNumber(anyString())).thenReturn("**** **** **** 1234");

        TransactionDto result = transactionService.transfer(request, "testuser");

        assertNotNull(result);
        assertEquals(new BigDecimal("900.00"), fromCard.getBalance());
        assertEquals(new BigDecimal("600.00"), toCard.getBalance());
        verify(cardRepository, times(2)).save(any(Card.class));
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void testTransfer_InsufficientFunds() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("2000.00"));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        assertThrows(InvalidOperationException.class, 
            () -> transactionService.transfer(request, "testuser"));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void testTransfer_SameCard() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(1L);
        request.setAmount(new BigDecimal("100.00"));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        assertThrows(InvalidOperationException.class, 
            () -> transactionService.transfer(request, "testuser"));
    }

    @Test
    void testTransfer_BlockedCard() {
        fromCard.setStatus(CardStatus.BLOCKED);

        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100.00"));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        assertThrows(InvalidOperationException.class, 
            () -> transactionService.transfer(request, "testuser"));
    }

    @Test
    void testTransfer_NotOwnedCard() {
        User anotherUser = User.builder()
                .id(2L)
                .username("anotheruser")
                .build();

        toCard.setOwner(anotherUser);

        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100.00"));

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        assertThrows(InvalidOperationException.class, 
            () -> transactionService.transfer(request, "testuser"));
    }
}
