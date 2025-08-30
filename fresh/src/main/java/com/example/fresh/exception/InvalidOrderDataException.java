package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidOrderDataException extends CustomException {
    public InvalidOrderDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}