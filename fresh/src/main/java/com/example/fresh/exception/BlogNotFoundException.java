package com.example.fresh.exception;

import org.springframework.http.HttpStatus;

public class BlogNotFoundException extends CustomException {
    public BlogNotFoundException(Integer id) {
        super("Không tìm thấy bài viết với id: " + id, HttpStatus.NOT_FOUND);
    }
}