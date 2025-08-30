package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidManufacturerDataException extends CustomException {
    public InvalidManufacturerDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}