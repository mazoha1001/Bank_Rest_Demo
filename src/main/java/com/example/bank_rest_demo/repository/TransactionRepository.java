package com.example.bank_rest_demo.repository;

import com.example.bank_rest_demo.entity.Card;
import com.example.bank_rest_demo.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Page<Transaction> findByFromCardOwnerOrToCardOwner(
            com.example.bank_rest_demo.entity.User fromOwner, 
            com.example.bank_rest_demo.entity.User toOwner, 
            Pageable pageable
    );
}
