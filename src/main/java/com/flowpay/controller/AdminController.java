package com.flowpay.controller;

import com.flowpay.dto.response.AdminUserResponse;
import com.flowpay.dto.response.EarningsSummaryResponse;
import com.flowpay.service.CashbackService;
import com.flowpay.service.UserService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Platform administration")
public class AdminController {

    private final UserService userService;
    private final CashbackService cashbackService;

    @GetMapping("/users")
    @Operation(summary = "List all users (paginated)")
    public ResponseEntity<ApiResponse<Page<AdminUserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(userService.getAllUsers(PageRequest.of(page, size)), "Users fetched successfully"));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user details with mandate and contribution info")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(userService.getUserById(id), "User fetched successfully"));
    }

    @GetMapping("/earnings/summary")
    @Operation(summary = "Get earnings summary by month")
    public ResponseEntity<ApiResponse<List<EarningsSummaryResponse>>> getEarningsSummary() {
        return ResponseEntity.ok(ApiResponse.success(cashbackService.getEarningsSummary(), "Earnings summary fetched"));
    }

    @GetMapping("/earnings")
    @Operation(summary = "Get earnings for a specific month")
    public ResponseEntity<ApiResponse<EarningsSummaryResponse>> getEarningsByMonth(
            @RequestParam String month) {
        return ResponseEntity.ok(ApiResponse.success(cashbackService.getEarningsByMonth(month), "Earnings fetched"));
    }
}
