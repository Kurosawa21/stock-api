package com.stockapp.demo.repository;

import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);
    boolean existsByRole(Role role);

    boolean existsByUsername(String username);
}