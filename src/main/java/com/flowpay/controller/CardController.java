package com.flowpay.controller;

import com.flowpay.dto.request.CreateCardRequest;
import com.flowpay.dto.request.ManualStatementRequest;
import com.flowpay.dto.request.UpdateCardRequest;
import com.flowpay.dto.response.CardResponse;
import com.flowpay.dto.response.PaymentResponse;
import com.flowpay.dto.response.StatementResponse;
import com.flowpay.entity.User;
import com.flowpay.repository.UserRepository;
import com.flowpay.service.CardService;
import com.flowpay.service.StatementService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Credit Cards", description = "Credit card management")
public class CardController {

    private final CardService cardService;
    private final StatementService statementService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Add a new credit card")
    public ResponseEntity<ApiResponse<CardResponse>> createCard(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(cardService.createCard(resolveUserId(userDetails), request), "Card added successfully"));
    }

    @GetMapping
    @Operation(summary = "Get all user's active cards")
    public ResponseEntity<ApiResponse<List<CardResponse>>> getUserCards(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(cardService.getUserCards(resolveUserId(userDetails)), "Cards fetched successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a specific card")
    public ResponseEntity<ApiResponse<CardResponse>> getCard(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(cardService.getCard(resolveUserId(userDetails), id), "Card fetched successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a credit card")
    public ResponseEntity<ApiResponse<CardResponse>> updateCard(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCardRequest request) {
        return ResponseEntity.ok(ApiResponse.success(cardService.updateCard(resolveUserId(userDetails), id, request), "Card updated successfully"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a credit card")
    public ResponseEntity<ApiResponse<Void>> deleteCard(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id) {
        cardService.deleteCard(resolveUserId(userDetails), id);
        return ResponseEntity.ok(ApiResponse.success(null, "Card deactivated successfully"));
    }

    @PostMapping("/{id}/sync")
    @Operation(summary = "Sync statement via Account Aggregator and schedule mandate pull")
    public ResponseEntity<ApiResponse<StatementResponse>> syncCard(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(cardService.syncCard(resolveUserId(userDetails), id), "Statement synced and mandate pull scheduled"));
    }

    @PostMapping("/{id}/statement")
    @Operation(summary = "Submit statement manually")
    public ResponseEntity<ApiResponse<StatementResponse>> addManualStatement(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id,
            @Valid @RequestBody ManualStatementRequest request) {
        var stmt = statementService.saveManualStatement(id, request);
        statementService.scheduleMandatePull(stmt);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        com.flowpay.dto.response.StatementResponse.builder()
                                .id(stmt.getId())
                                .cardId(stmt.getCard().getId())
                                .statementMonth(stmt.getStatementMonth())
                                .totalDue(stmt.getTotalDue())
                                .minimumDue(stmt.getMinimumDue())
                                .dueDate(stmt.getDueDate())
                                .paymentStatus(stmt.getPaymentStatus())
                                .build(),
                        "Manual statement submitted"));
    }

    @GetMapping("/{id}/statements")
    @Operation(summary = "Get all statements for a card")
    public ResponseEntity<ApiResponse<List<StatementResponse>>> getStatements(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(cardService.getStatements(resolveUserId(userDetails), id), "Statements fetched successfully"));
    }

    @GetMapping("/{id}/payments")
    @Operation(summary = "Get all payment transactions for a card")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPayments(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(cardService.getPayments(resolveUserId(userDetails), id), "Payments fetched successfully"));
    }

    private UUID resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "email", userDetails.getUsername()));
        return user.getId();
    }
}
