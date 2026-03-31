package com.flowpay.controller;

import com.flowpay.dto.request.InvestBondRequest;
import com.flowpay.dto.response.BondResponse;
import com.flowpay.dto.response.LiquidityLogResponse;
import com.flowpay.dto.response.PoolLedgerResponse;
import com.flowpay.dto.response.PoolStatusResponse;
import com.flowpay.entity.PaymentTransaction;
import com.flowpay.service.BondService;
import com.flowpay.service.PaymentService;
import com.flowpay.service.PoolService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/pool")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Pool", description = "Pool management")
public class AdminPoolController {

    private final PoolService poolService;
    private final BondService bondService;
    private final PaymentService paymentService;

    @GetMapping("/status")
    @Operation(summary = "Get pool status")
    public ResponseEntity<ApiResponse<PoolStatusResponse>> getPoolStatus() {
        return ResponseEntity.ok(ApiResponse.success(poolService.getPoolStatus(), "Pool status fetched"));
    }

    @GetMapping("/ledger")
    @Operation(summary = "Get pool ledger (paginated)")
    public ResponseEntity<ApiResponse<Page<PoolLedgerResponse>>> getPoolLedger(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(poolService.getPoolLedger(PageRequest.of(page, size)), "Pool ledger fetched"));
    }

    @GetMapping("/payments")
    @Operation(summary = "Get payment transactions (paginated)")
    public ResponseEntity<ApiResponse<Page<PaymentTransaction>>> getPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getAllTransactions(PageRequest.of(page, size)), "Payments fetched"));
    }

    @PostMapping("/invest")
    @Operation(summary = "Manually trigger bond investment")
    public ResponseEntity<ApiResponse<BondResponse>> invest(@Valid @RequestBody InvestBondRequest request) {
        var bond = bondService.purchaseBond(request.getAmount());
        return ResponseEntity.ok(ApiResponse.success(bondService.getBond(bond.getId()), "Bond investment triggered"));
    }

    @PostMapping("/redeem/{bondId}")
    @Operation(summary = "Early-redeem a bond and return funds to pool")
    public ResponseEntity<ApiResponse<Void>> redeemBond(@PathVariable UUID bondId) {
        bondService.redeemBond(bondId);
        return ResponseEntity.ok(ApiResponse.success(null, "Bond redeemed successfully"));
    }

    @GetMapping("/liquidity-log")
    @Operation(summary = "Get liquidity log")
    public ResponseEntity<ApiResponse<List<LiquidityLogResponse>>> getLiquidityLog(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(ApiResponse.success(poolService.getLiquidityLog(days), "Liquidity log fetched"));
    }
}
