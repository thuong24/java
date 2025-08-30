package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidTagDataException extends CustomException {
    public InvalidTagDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}