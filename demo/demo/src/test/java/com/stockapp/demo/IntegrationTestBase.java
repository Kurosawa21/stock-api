package com.stockapp.demo;

//import com.stockapp.demo.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")          // active ton service de catégories, et `validate` + open-in-view false
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mvc;

    // Faux décodeur : les tests ne contactent jamais Keycloak
    @MockitoBean
    protected JwtDecoder jwtDecoder;

    // Simule une requête authentifiée avec le rôle donné ("ADMIN" ou "GESTIONNAIRE")
    protected static RequestPostProcessor jetonAvecRole(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
//
//    @Autowired protected AppUserRepository userRepository;
//    @Autowired protected PasswordEncoder passwordEncoder;
//
//    protected static final String MOT_DE_PASSE_TEST = "MotDePasseTest12345";
//    private final List<AppUser> utilisateursACreer = new ArrayList<>();
//
//    protected AppUser creerUtilisateur(Role role) {
//        String nom = "it-" + UUID.randomUUID().toString().substring(0, 8);
//        AppUser u = userRepository.save(new AppUser(nom, passwordEncoder.encode(MOT_DE_PASSE_TEST), role));
//        utilisateursACreer.add(u);
//        return u;
//    }
//
//    protected void aSupprimer(AppUser utilisateur) {
//        utilisateursACreer.add(utilisateur);
//    }
//
//    protected String login(String username, String motDePasse) throws Exception {
//        String corps = """
//                {"username": "%s", "password": "%s"}
//                """.formatted(username, motDePasse);
//        String json = mvc.perform(post("/api/auth/login").contentType(String.valueOf(MediaType.APPLICATION_JSON)).content(corps))
//                .andExpect(status().isOk())
//                .andReturn().getResponse().getContentAsString();
//        return JsonPath.read(json, "$.accessToken");
//    }
//
//    protected String tokenPour(Role role) throws Exception {
//        return login(creerUtilisateur(role).getUsername(), MOT_DE_PASSE_TEST);
//    }
//
//    @AfterEach
//    void supprimerLesUtilisateursDeTest() {
//        userRepository.deleteAll(utilisateursACreer);
//        utilisateursACreer.clear();
//    }
}