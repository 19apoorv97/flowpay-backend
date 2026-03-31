package com.flowpay.mapper;

import com.flowpay.dto.response.AdminUserResponse;
import com.flowpay.dto.response.UserResponse;
import com.flowpay.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserMapper {

    UserResponse toUserResponse(User user);

    @Mapping(target = "totalContribution", ignore = true)
    AdminUserResponse toAdminUserResponse(User user);
}
