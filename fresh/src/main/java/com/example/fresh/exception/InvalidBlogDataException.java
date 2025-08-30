package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class InvalidBlogDataException extends CustomException {
    public InvalidBlogDataException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}