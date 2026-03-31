package com.flowpay.controller;

import com.flowpay.dto.response.PoolContributionResponse;
import com.flowpay.dto.response.PoolPaymentResponse;
import com.flowpay.entity.User;
import com.flowpay.repository.UserRepository;
import com.flowpay.service.PoolService;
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
@RequestMapping("/api/pool")
@RequiredArgsConstructor
@Tag(name = "Pool", description = "User pool contribution and payment views")
public class PoolController {

    private final PoolService poolService;
    private final UserRepository userRepository;

    @GetMapping("/my-contributions")
    @Operation(summary = "Get my pool contributions")
    public ResponseEntity<ApiResponse<List<PoolContributionResponse>>> getMyContributions(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                poolService.getMyContributions(resolveUserId(userDetails)),
                "Contributions fetched successfully"));
    }

    @GetMapping("/my-payments")
    @Operation(summary = "Get my bills paid from pool")
    public ResponseEntity<ApiResponse<List<PoolPaymentResponse>>> getMyPayments(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                poolService.getMyPayments(resolveUserId(userDetails)),
                "Payment history fetched successfully"));
    }

    private UUID resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "email", userDetails.getUsername()));
        return user.getId();
    }
}
