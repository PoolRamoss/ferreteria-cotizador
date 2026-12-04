package com.ferrecotiza.common;

import java.util.Map;

/** Regla de negocio violada (duplicados, estados inválidos, stock insuficiente...). */
public class ConflictException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public ConflictException(String message) {
        this(message, Map.of());
    }

    public ConflictException(String message, String field) {
        this(message, Map.of(field, message));
    }

    public ConflictException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
