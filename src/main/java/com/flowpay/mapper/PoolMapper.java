package com.flowpay.mapper;

import com.flowpay.dto.response.PoolContributionResponse;
import com.flowpay.dto.response.PoolLedgerResponse;
import com.flowpay.dto.response.PoolStatusResponse;
import com.flowpay.entity.PoolAccount;
import com.flowpay.entity.PoolLedger;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface PoolMapper {

    @Mapping(target = "fundedUserMaskedName", ignore = true)
    @Mapping(target = "fundedBillAmount", ignore = true)
    PoolContributionResponse toPoolContributionResponse(PoolLedger ledger);

    @Mapping(target = "userEmail", source = "user.email")
    @Mapping(target = "userName", source = "user.name")
    @Mapping(target = "usedForUserEmail", source = "usedForUser.email")
    PoolLedgerResponse toPoolLedgerResponse(PoolLedger ledger);

    PoolStatusResponse toPoolStatusResponse(PoolAccount poolAccount);
}
