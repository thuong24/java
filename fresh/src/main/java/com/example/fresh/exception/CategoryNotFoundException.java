package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class CategoryNotFoundException extends CustomException {
    public CategoryNotFoundException(Integer id) {
        super("Không tìm thấy danh mục với id: " + id, HttpStatus.NOT_FOUND);
    }
}