package com.flowpay.mapper;

import com.flowpay.dto.response.CashbackHistoryResponse;
import com.flowpay.entity.CashbackLedger;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CashbackMapper {

    @Mapping(target = "avgContribution", source = "avgPoolContribution")
    @Mapping(target = "grossReturn", source = "grossBondReturnShare")
    @Mapping(target = "platformFee", source = "platformFeeDeducted")
    CashbackHistoryResponse toCashbackHistoryResponse(CashbackLedger ledger);
}
