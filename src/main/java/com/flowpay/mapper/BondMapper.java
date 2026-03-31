package com.flowpay.mapper;

import com.flowpay.dto.response.BondResponse;
import com.flowpay.entity.BondInvestment;
import org.mapstruct.Mapper;

@Mapper
public interface BondMapper {
    BondResponse toBondResponse(BondInvestment bond);
}
