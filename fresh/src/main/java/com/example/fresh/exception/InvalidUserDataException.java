package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidUserDataException extends CustomException {
    public InvalidUserDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}