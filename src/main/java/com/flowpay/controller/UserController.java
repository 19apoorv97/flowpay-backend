package com.flowpay.controller;

import com.flowpay.dto.request.UpdateUserRequest;
import com.flowpay.dto.response.DashboardResponse;
import com.flowpay.dto.response.UserResponse;
import com.flowpay.dto.response.WalletResponse;
import com.flowpay.entity.User;
import com.flowpay.repository.UserRepository;
import com.flowpay.service.UserService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile and dashboard")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<ApiResponse<UserResponse>> getMe(@AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(userService.getMe(userId), "Profile fetched successfully"));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateUserRequest request) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(userService.updateMe(userId, request), "Profile updated successfully"));
    }

    @GetMapping("/me/dashboard")
    @Operation(summary = "Get user dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(@AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(userService.getDashboard(userId), "Dashboard fetched successfully"));
    }

    @GetMapping("/me/wallet")
    @Operation(summary = "Get user wallet and cashback history")
    public ResponseEntity<ApiResponse<WalletResponse>> getWallet(@AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(userService.getWallet(userId), "Wallet fetched successfully"));
    }

    private UUID resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "email", userDetails.getUsername()));
        return user.getId();
    }
}
