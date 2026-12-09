package com.stockapp.demo.dto.request;

import com.stockapp.demo.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,50}",
                message = "3 à 50 caractères : minuscules, chiffres, point, tiret, tiret bas") String username,
        @NotBlank @Size(min = 12, max = 72, message = "entre 12 et 72 caractères") String password,
        @NotNull Role role) {

    // un record affiche tous ses champs : on masque le mot de passe pour qu'il ne parte jamais dans un log
    @Override
    public String toString() {
        return "CreateUserRequest[username=" + username + ", role=" + role + "]";
    }
}