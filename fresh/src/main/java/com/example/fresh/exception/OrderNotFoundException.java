package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class OrderNotFoundException extends CustomException {
    public OrderNotFoundException(Integer id) {
        super("Không tìm thấy đơn hàng với id: " + id, HttpStatus.NOT_FOUND);
    }
}