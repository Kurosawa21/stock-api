package com.stockapp.demo.service;

import com.stockapp.demo.dto.request.CreateUserRequest;
import com.stockapp.demo.dto.response.UserResponse;
import com.stockapp.demo.exception.DuplicateUsernameException;
import com.stockapp.demo.exception.ResourceNotFoundException;
import com.stockapp.demo.mapper.UserMapper;
import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.repository.AppUserRepository;
import com.stockapp.demo.service.interfaces.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;
    private final UserMapper mapper;

    public UserServiceImpl(AppUserRepository repository, PasswordEncoder encoder, UserMapper mapper) {
        this.repository = repository;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public UserResponse creer(CreateUserRequest request) {
        // on vérifie AVANT de hacher : BCrypt est volontairement lent
        if (repository.existsByUsername(request.username())) {
            throw new DuplicateUsernameException(request.username());
        }
        AppUser user = new AppUser(request.username(), encoder.encode(request.password()), request.role());
        return mapper.toResponse(repository.save(user));
    }

    @Override
    public Page<UserResponse> lister(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toResponse);
    }

    @Override
    public UserResponse obtenir(Long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
    }
}