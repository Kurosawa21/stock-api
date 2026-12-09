package com.stockapp.demo.repository;

import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.security.AdminBootstrapRunner;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {

    @Mock
    private AppUserRepository repository;
    @Mock private PasswordEncoder encoder;

    private AdminBootstrapRunner runner(String username, String password) {
        return new AdminBootstrapRunner(repository, encoder, username, password);
    }

    @Test
    @DisplayName("un administrateur existe déjà : rien n'est créé")
    void admin_existe() {
        when(repository.existsByRole(Role.ADMIN)).thenReturn(true);

        runner("admin", "mot-de-passe-initial").run(null);

        verify(repository, never()).save(any());
        verifyNoInteractions(encoder);
    }

    @Test
    @DisplayName("aucun administrateur et identifiants absents : rien n'est créé")
    void identifiants_absents() {
        when(repository.existsByRole(Role.ADMIN)).thenReturn(false);

        runner("", "").run(null);

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("aucun administrateur et identifiants fournis : un ADMIN au mot de passe haché est créé")
    void creation() {
        when(repository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(encoder.encode("mot-de-passe-initial")).thenReturn("HASH");

        runner("admin", "mot-de-passe-initial").run(null);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("admin");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("HASH");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.ADMIN);
    }
}