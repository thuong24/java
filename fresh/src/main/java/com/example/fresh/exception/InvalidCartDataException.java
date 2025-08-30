package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidCartDataException extends CustomException {
    public InvalidCartDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}