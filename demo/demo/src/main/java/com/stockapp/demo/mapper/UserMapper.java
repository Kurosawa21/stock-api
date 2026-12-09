package com.stockapp.demo.mapper;

import com.stockapp.demo.dto.response.UserResponse;
import com.stockapp.demo.model.AppUser;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    UserResponse toResponse(AppUser user);
}