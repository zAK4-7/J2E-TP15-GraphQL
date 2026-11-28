package com.example.banque.exceptions;

/**
 * Business error reported to the GraphQL client with its own message
 * (for instance "Compte 42 not found").
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}