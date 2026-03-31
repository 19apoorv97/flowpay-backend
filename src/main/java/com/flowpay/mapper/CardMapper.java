package com.flowpay.mapper;

import com.flowpay.dto.response.CardResponse;
import com.flowpay.entity.CreditCard;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CardMapper {
    @Mapping(target = "isActive", source = "active")
    CardResponse toCardResponse(CreditCard card);
}
