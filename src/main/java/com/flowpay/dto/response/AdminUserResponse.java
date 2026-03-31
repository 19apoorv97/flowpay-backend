package com.flowpay.dto.response;

import com.flowpay.enums.KycStatus;
import com.flowpay.enums.MandateStatus;
import com.flowpay.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class AdminUserResponse {
    private UUID id;
    private String name;
    private String email;
    private String phone;
    private Role role;
    private KycStatus kycStatus;
    private MandateStatus mandateStatus;
    private String mandateReferenceId;
    private BigDecimal walletBalance;
    private BigDecimal totalContribution;
    private LocalDateTime createdAt;
}
