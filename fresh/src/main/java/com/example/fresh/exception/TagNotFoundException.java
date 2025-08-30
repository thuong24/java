package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class TagNotFoundException extends CustomException {
    public TagNotFoundException(Integer id) {
        super("Không tìm thấy tag với id: " + id, HttpStatus.NOT_FOUND);
    }
}