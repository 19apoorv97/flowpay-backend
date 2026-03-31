package com.flowpay.mapper;

import com.flowpay.dto.response.StatementResponse;
import com.flowpay.entity.CardStatement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface StatementMapper {

    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "cardNickname", source = "card.cardNickname")
    @Mapping(target = "bankName", source = "card.bankName")
    @Mapping(target = "last4Digits", source = "card.last4Digits")
    StatementResponse toStatementResponse(CardStatement statement);
}
