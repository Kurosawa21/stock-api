package com.stockapp.demo.service.interfaces;

import com.stockapp.demo.dto.request.CreateUserRequest;
import com.stockapp.demo.dto.response.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserResponse creer(CreateUserRequest request);
    Page<UserResponse> lister(Pageable pageable);
    UserResponse obtenir(Long id);
}