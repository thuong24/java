package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class ManufacturerNotFoundException extends CustomException {
    public ManufacturerNotFoundException(Integer id) {
        super("Không tìm thấy nhà sản xuất với id: " + id, HttpStatus.NOT_FOUND);
    }
}