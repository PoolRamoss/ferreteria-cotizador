package com.ferrecotiza.common;

import java.util.Map;

/** La petición es sintácticamente válida pero incumple una regla de validación (HTTP 400). */
public class InvalidRequestException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidRequestException(String field, String message) {
        super(message);
        this.fieldErrors = Map.of(field, message);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
