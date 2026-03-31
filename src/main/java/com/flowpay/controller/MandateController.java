package com.flowpay.controller;

import com.flowpay.dto.request.MandateSetupRequest;
import com.flowpay.dto.response.MandateStatusResponse;
import com.flowpay.entity.User;
import com.flowpay.repository.UserRepository;
import com.flowpay.service.MandateService;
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
@RequestMapping("/api/mandate")
@RequiredArgsConstructor
@Tag(name = "Mandate", description = "NACH mandate management")
public class MandateController {

    private final MandateService mandateService;
    private final UserRepository userRepository;

    @PostMapping("/setup")
    @Operation(summary = "Set up NACH mandate")
    public ResponseEntity<ApiResponse<MandateStatusResponse>> setupMandate(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody MandateSetupRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                mandateService.setupMandate(resolveUserId(userDetails), request),
                "Mandate set up successfully"));
    }

    @GetMapping("/status")
    @Operation(summary = "Get mandate status")
    public ResponseEntity<ApiResponse<MandateStatusResponse>> getMandateStatus(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                mandateService.getMandateStatus(resolveUserId(userDetails)),
                "Mandate status fetched"));
    }

    @PostMapping("/pause")
    @Operation(summary = "Pause mandate")
    public ResponseEntity<ApiResponse<Void>> pauseMandate(@AuthenticationPrincipal UserDetails userDetails) {
        mandateService.pauseMandate(resolveUserId(userDetails));
        return ResponseEntity.ok(ApiResponse.success(null, "Mandate paused successfully"));
    }

    @PostMapping("/resume")
    @Operation(summary = "Resume mandate")
    public ResponseEntity<ApiResponse<Void>> resumeMandate(@AuthenticationPrincipal UserDetails userDetails) {
        mandateService.resumeMandate(resolveUserId(userDetails));
        return ResponseEntity.ok(ApiResponse.success(null, "Mandate resumed successfully"));
    }

    private UUID resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "email", userDetails.getUsername()));
        return user.getId();
    }
}
