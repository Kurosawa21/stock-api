package com.stockapp.demo.service;

import com.stockapp.demo.dto.request.CreateUserRequest;
import com.stockapp.demo.dto.response.UserResponse;
import com.stockapp.demo.exception.DuplicateUsernameException;
import com.stockapp.demo.mapper.UserMapper;
import com.stockapp.demo.mapper.UserMapperImpl;
import com.stockapp.demo.model.AppUser;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.repository.AppUserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private AppUserRepository repository;
    @Mock private PasswordEncoder encoder;
    @Spy
    private UserMapper mapper = new UserMapperImpl();
    @InjectMocks
    private UserServiceImpl service;

    @Test
    @DisplayName("creer : le mot de passe est haché avant l'enregistrement, jamais stocké en clair")
    void creer_hache_le_mot_de_passe() {
        when(repository.existsByUsername("alice")).thenReturn(false);
        when(encoder.encode("MotDePasse12345")).thenReturn("$2a$10$hash");
        when(repository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });

        UserResponse reponse = service.creer(new CreateUserRequest("alice", "MotDePasse12345", Role.GESTIONNAIRE));

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10$hash");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.GESTIONNAIRE);
        assertThat(captor.getValue().isEnabled()).isTrue();
        assertThat(reponse.id()).isEqualTo(5L);
    }

    @Test
    @DisplayName("creer : nom déjà pris, exception avant tout hachage et rien d'enregistré")
    void creer_doublon() {
        when(repository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(new CreateUserRequest("alice", "MotDePasse12345", Role.ADMIN)))
                .isInstanceOf(DuplicateUsernameException.class);

        verifyNoInteractions(encoder);
        verify(repository, never()).save(any());
    }
}