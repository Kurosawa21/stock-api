/*
package com.stockapp.demo.security;

import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.repository.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevUserInitializer implements ApplicationRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;

    public DevUserInitializer(AppUserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        creerSiAbsent("admin", "admin123", Role.ADMIN);
        creerSiAbsent("gestionnaire", "gest123", Role.GESTIONNAIRE);
    }

    private void creerSiAbsent(String username, String motDePasse, Role role) {
        if (!repository.existsByUsername(username)) {
            repository.save(new AppUser(username, encoder.encode(motDePasse), role));
        }
    }
}*/
