package com.stockapp.demo.exception;

public class DuplicateUsernameException extends RuntimeException {

    public DuplicateUsernameException(String username) {
        super("Le nom d'utilisateur " + username + " est déjà utilisé");
    }
}