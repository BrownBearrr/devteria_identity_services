package com.devteria.identity_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.devteria.identity_service.dto.request.UserCreationRequest;
import com.devteria.identity_service.dto.request.UserUpdateRequest;
import com.devteria.identity_service.dto.response.UserResponse;
import com.devteria.identity_service.entity.User;

@Mapper(componentModel = "spring") ///  annotation của mapstruct
public interface UserMapper {
    User toUser(UserCreationRequest request);

    /// @Mapping(source = "password", target = "password", ignore = true) /// nếu không có mapping thì sẽ tự động trả về 1 user giống hệt , nếu có thì sẽ trả về 1 user theo cấu hình có trong mapping
    UserResponse toUserResponse(User user);

    @Mapping(target = "roles", ignore = true)
    void updateUser(@MappingTarget User user, UserUpdateRequest request);
}
