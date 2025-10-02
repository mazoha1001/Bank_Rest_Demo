package com.example.bank_rest_demo.controller;

import com.example.bank_rest_demo.dto.CardDto;
import com.example.bank_rest_demo.entity.CardStatus;
import com.example.bank_rest_demo.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Cards", description = "Card management endpoints for users")
public class CardController {

    private final CardService cardService;

    @GetMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get user's cards with optional filtering")
    public ResponseEntity<Page<CardDto>> getUserCards(
            Authentication authentication,
            @RequestParam(required = false) CardStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        String username = authentication.getName();
        return ResponseEntity.ok(cardService.getUserCards(username, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get card by ID")
    public ResponseEntity<CardDto> getCardById(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(cardService.getCardById(id, username));
    }

    @PostMapping("/{id}/block")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Request to block own card")
    public ResponseEntity<CardDto> blockCard(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(cardService.blockCard(id, username));
    }
}
