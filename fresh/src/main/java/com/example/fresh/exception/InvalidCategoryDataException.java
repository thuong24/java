package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidCategoryDataException extends CustomException {
    public InvalidCategoryDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}