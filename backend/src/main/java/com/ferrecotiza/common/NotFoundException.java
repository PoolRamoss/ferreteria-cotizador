package com.ferrecotiza.common;

/** El recurso solicitado no existe. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
