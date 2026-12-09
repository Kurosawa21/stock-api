package com.stockapp.demo.security;

import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    public AdminBootstrapRunner(AppUserRepository repository, PasswordEncoder encoder,
                                @Value("${app.bootstrap.admin.username:}") String username,
                                @Value("${app.bootstrap.admin.password:}") String password) {
        this.repository = repository;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.existsByRole(Role.ADMIN)) {
            return;                                     // l'amorçage ne sert qu'une fois
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("Aucun administrateur n'existe et app.bootstrap.admin.* n'est pas défini : "
                    + "personne ne pourra gérer les utilisateurs.");
            return;
        }
        repository.save(new AppUser(username, encoder.encode(password), Role.ADMIN));
        log.info("Administrateur initial '{}' créé.", username);      // jamais le mot de passe
    }
}