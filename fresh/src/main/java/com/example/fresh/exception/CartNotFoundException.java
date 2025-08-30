package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class CartNotFoundException extends CustomException {
    public CartNotFoundException(Long id) {
        super("Không tìm thấy giỏ hàng với id: " + id, HttpStatus.NOT_FOUND);
    }

    public CartNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}