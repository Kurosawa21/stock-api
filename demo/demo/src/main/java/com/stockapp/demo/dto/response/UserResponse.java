package com.stockapp.demo.dto.response;

import com.stockapp.demo.model.Role;

public record UserResponse(Long id, String username, Role role, boolean enabled) {
}