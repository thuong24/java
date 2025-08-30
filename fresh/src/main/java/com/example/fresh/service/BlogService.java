package com.example.fresh.service;

import com.example.fresh.dto.BlogDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BlogService {
    BlogDto createBlog(BlogDto blogDto);
    BlogDto getBlogById(Integer id);
    Page<BlogDto> getAllBlogs(Pageable pageable);
    BlogDto updateBlog(Integer id, BlogDto blogDto);
    void deleteBlog(Integer id);
    Page<BlogDto> getBlogsByUserId(Long userId, Pageable pageable);
}