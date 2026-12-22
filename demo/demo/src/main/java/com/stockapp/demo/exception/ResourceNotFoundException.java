package com.stockapp.demo.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Long id) {

        super(resource + " introuvable avec l'id " + id);
    }
    public ResourceNotFoundException(String resource, String name) {

        super(resource + " introuvable avec le nom " + name);
    }
}