package com.flowpay.controller;

import com.flowpay.dto.request.CreateBondRequest;
import com.flowpay.dto.response.BondResponse;
import com.flowpay.dto.response.BondSummaryResponse;
import com.flowpay.service.BondService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/bonds")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Bonds", description = "Bond investment management")
public class AdminBondController {

    private final BondService bondService;

    @GetMapping
    @Operation(summary = "List all bonds")
    public ResponseEntity<ApiResponse<List<BondResponse>>> getBonds() {
        return ResponseEntity.ok(ApiResponse.success(bondService.getBonds(), "Bonds fetched successfully"));
    }

    @PostMapping
    @Operation(summary = "Create/purchase a new bond")
    public ResponseEntity<ApiResponse<BondResponse>> createBond(@Valid @RequestBody CreateBondRequest request) {
        var purchased = bondService.purchaseBond(request.getInvestedAmount());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(bondService.getBond(purchased.getId()), "Bond created successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get bond details")
    public ResponseEntity<ApiResponse<BondResponse>> getBond(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(bondService.getBond(id), "Bond fetched successfully"));
    }

    @PostMapping("/{id}/redeem")
    @Operation(summary = "Redeem a bond early")
    public ResponseEntity<ApiResponse<Void>> redeemBond(@PathVariable UUID id) {
        bondService.redeemBond(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Bond redeemed successfully"));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get bond portfolio summary")
    public ResponseEntity<ApiResponse<BondSummaryResponse>> getBondSummary() {
        return ResponseEntity.ok(ApiResponse.success(bondService.getBondSummary(), "Bond summary fetched"));
    }
}
