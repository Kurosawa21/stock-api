package com.stockapp.demo;

import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.RequestEntity.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserManagementIntegrationTest extends IntegrationTestBase {

    private String corps(String username, Role role) {
        return """
                {"username": "%s", "password": "%s", "role": "%s"}
                """.formatted(username, MOT_DE_PASSE_TEST, role);
    }

    private static String bearer(String jeton) {
        return "Bearer " + jeton;
    }

    @Test
    @DisplayName("un admin crée un compte : mot de passe haché en base, et le compte peut se connecter")
    void creation_puis_connexion() throws Exception {
        String admin = tokenPour(Role.ADMIN);
        String nom = "it-" + UUID.randomUUID().toString().substring(0, 8);

        mvc.perform(MockMvcRequestBuilders.post("/api/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(corps(nom, Role.GESTIONNAIRE)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.username").value(nom))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        AppUser enBase = userRepository.findByUsername(nom).orElseThrow();
        aSupprimer(enBase);
        assertThat(enBase.getPasswordHash()).isNotEqualTo(MOT_DE_PASSE_TEST).startsWith("$2");
        assertThat(enBase.getRole()).isEqualTo(Role.GESTIONNAIRE);

        assertThat(login(nom, MOT_DE_PASSE_TEST)).isNotBlank();       // le nouveau compte se connecte
    }

    @Test
    @DisplayName("un gestionnaire ne peut pas créer d'utilisateur : 403")
    void gestionnaire_refuse() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/users").header("Authorization", bearer(tokenPour(Role.GESTIONNAIRE)))
                        .contentType(MediaType.APPLICATION_JSON).content(corps("it-refuse", Role.ADMIN)))
                .andExpect(status().isForbidden());

        assertThat(userRepository.existsByUsername("it-refuse")).isFalse();
    }

    @Test
    @DisplayName("deux créations du même nom : la seconde est refusée en 409")
    void nom_deja_pris() throws Exception {
        String admin = tokenPour(Role.ADMIN);
        String nom = "it-" + UUID.randomUUID().toString().substring(0, 8);

        mvc.perform(MockMvcRequestBuilders.post("/api/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(corps(nom, Role.GESTIONNAIRE)))
                .andExpect(status().isCreated());
        userRepository.findByUsername(nom).ifPresent(this::aSupprimer);

        mvc.perform(MockMvcRequestBuilders.post("/api/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(corps(nom, Role.GESTIONNAIRE)))
                .andExpect(status().isConflict());
    }
}