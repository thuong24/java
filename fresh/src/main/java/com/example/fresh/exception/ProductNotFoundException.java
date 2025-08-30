package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class ProductNotFoundException extends CustomException {
    public ProductNotFoundException(Integer id) {
        super("Product not found with id: " + id, HttpStatus.NOT_FOUND);
    }
}