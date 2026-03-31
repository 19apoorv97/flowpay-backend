package com.flowpay.dto.response;

import com.flowpay.enums.MandateStatus;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MandateStatusResponse {
    private MandateStatus mandateStatus;
    private String mandateReferenceId;
}
