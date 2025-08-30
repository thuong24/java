package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidProductDataException extends CustomException {
    public InvalidProductDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}