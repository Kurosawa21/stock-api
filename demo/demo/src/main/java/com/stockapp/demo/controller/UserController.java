package com.stockapp.demo.controller;

import com.stockapp.demo.dto.request.CreateUserRequest;
import com.stockapp.demo.dto.response.PageResponse;
import com.stockapp.demo.dto.response.UserResponse;
import com.stockapp.demo.service.interfaces.UserService;
import com.stockapp.demo.util.TriAutorise;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private static final Set<String> TRIS_AUTORISES = Set.of("id", "username", "role");

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> creer(@Valid @RequestBody CreateUserRequest request) {
        UserResponse cree = userService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @GetMapping
    public PageResponse<UserResponse> lister(
            @ParameterObject @PageableDefault(size = 10, sort = "username") Pageable pageable) {
        TriAutorise.verifier(pageable, TRIS_AUTORISES);
        return PageResponse.from(userService.lister(pageable));
    }

    @GetMapping("/{id}")
    public UserResponse obtenir(@PathVariable Long id) {
        return userService.obtenir(id);
    }
}