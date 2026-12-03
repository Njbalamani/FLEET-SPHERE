package com.fleetsphere.common;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(message, org.springframework.http.HttpStatus.NOT_FOUND);
    }
}
