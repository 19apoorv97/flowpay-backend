package com.flowpay.controller;

import com.flowpay.dto.response.CashbackHistoryResponse;
import com.flowpay.dto.response.CurrentMonthCashbackResponse;
import com.flowpay.entity.User;
import com.flowpay.repository.UserRepository;
import com.flowpay.service.CashbackService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cashback")
@RequiredArgsConstructor
@Tag(name = "Cashback", description = "Cashback history and estimates")
public class CashbackController {

    private final CashbackService cashbackService;
    private final UserRepository userRepository;

    @GetMapping("/history")
    @Operation(summary = "Get cashback history")
    public ResponseEntity<ApiResponse<List<CashbackHistoryResponse>>> getCashbackHistory(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                cashbackService.getCashbackHistory(resolveUserId(userDetails)),
                "Cashback history fetched successfully"));
    }

    @GetMapping("/current-month")
    @Operation(summary = "Get current month estimated cashback")
    public ResponseEntity<ApiResponse<CurrentMonthCashbackResponse>> getCurrentMonthEstimate(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                cashbackService.getCurrentMonthEstimate(resolveUserId(userDetails)),
                "Current month estimate fetched successfully"));
    }

    private UUID resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "email", userDetails.getUsername()));
        return user.getId();
    }
}
