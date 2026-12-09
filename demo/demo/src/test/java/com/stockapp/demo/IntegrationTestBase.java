package com.stockapp.demo;

import com.jayway.jsonpath.JsonPath;
import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.repository.AppUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")          // active ton service de catégories, et `validate` + open-in-view false
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired protected AppUserRepository userRepository;
    @Autowired protected PasswordEncoder passwordEncoder;

    protected static final String MOT_DE_PASSE_TEST = "MotDePasseTest12345";
    private final List<AppUser> utilisateursACreer = new ArrayList<>();

    protected AppUser creerUtilisateur(Role role) {
        String nom = "it-" + UUID.randomUUID().toString().substring(0, 8);
        AppUser u = userRepository.save(new AppUser(nom, passwordEncoder.encode(MOT_DE_PASSE_TEST), role));
        utilisateursACreer.add(u);
        return u;
    }

    protected void aSupprimer(AppUser utilisateur) {
        utilisateursACreer.add(utilisateur);
    }

    protected String login(String username, String motDePasse) throws Exception {
        String corps = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, motDePasse);
        String json = mvc.perform(post("/api/auth/login").contentType(String.valueOf(MediaType.APPLICATION_JSON)).content(corps))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.accessToken");
    }

    protected String tokenPour(Role role) throws Exception {
        return login(creerUtilisateur(role).getUsername(), MOT_DE_PASSE_TEST);
    }

    @AfterEach
    void supprimerLesUtilisateursDeTest() {
        userRepository.deleteAll(utilisateursACreer);
        utilisateursACreer.clear();
    }
}