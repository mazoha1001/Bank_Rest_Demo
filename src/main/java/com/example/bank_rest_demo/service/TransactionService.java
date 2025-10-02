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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionUtil encryptionUtil;

    @Transactional
    public TransactionDto transfer(TransferRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Card fromCard = cardRepository.findById(request.getFromCardId())
                .orElseThrow(() -> new ResourceNotFoundException("From card not found"));

        Card toCard = cardRepository.findById(request.getToCardId())
                .orElseThrow(() -> new ResourceNotFoundException("To card not found"));

        if (!fromCard.getOwner().getId().equals(user.getId()) || 
            !toCard.getOwner().getId().equals(user.getId())) {
            throw new InvalidOperationException("You can only transfer between your own cards");
        }

        if (fromCard.getId().equals(toCard.getId())) {
            throw new InvalidOperationException("Cannot transfer to the same card");
        }

        if (fromCard.getStatus() != CardStatus.ACTIVE) {
            throw new InvalidOperationException("From card is not active");
        }

        if (toCard.getStatus() != CardStatus.ACTIVE) {
            throw new InvalidOperationException("To card is not active");
        }

        if (fromCard.getExpiryDate().isBefore(LocalDate.now())) {
            fromCard.setStatus(CardStatus.EXPIRED);
            cardRepository.save(fromCard);
            throw new InvalidOperationException("From card has expired");
        }

        if (toCard.getExpiryDate().isBefore(LocalDate.now())) {
            toCard.setStatus(CardStatus.EXPIRED);
            cardRepository.save(toCard);
            throw new InvalidOperationException("To card has expired");
        }

        if (fromCard.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InvalidOperationException("Insufficient funds");
        }

        fromCard.setBalance(fromCard.getBalance().subtract(request.getAmount()));
        toCard.setBalance(toCard.getBalance().add(request.getAmount()));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);

        Transaction transaction = Transaction.builder()
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(request.getAmount())
                .description(request.getDescription())
                .build();

        transaction = transactionRepository.save(transaction);

        return mapToDto(transaction);
    }

    @Transactional(readOnly = true)
    public Page<TransactionDto> getUserTransactions(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Page<Transaction> transactions = transactionRepository.findByFromCardOwnerOrToCardOwner(user, user, pageable);
        
        return transactions.map(this::mapToDto);
    }

    private TransactionDto mapToDto(Transaction transaction) {
        return TransactionDto.builder()
                .id(transaction.getId())
                .fromCardMasked(encryptionUtil.maskCardNumber(transaction.getFromCard().getEncryptedCardNumber()))
                .toCardMasked(encryptionUtil.maskCardNumber(transaction.getToCard().getEncryptedCardNumber()))
                .amount(transaction.getAmount())
                .transactionDate(transaction.getTransactionDate())
                .description(transaction.getDescription())
                .build();
    }
}
