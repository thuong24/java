package com.example.fresh.controller;

import com.example.fresh.dto.BlogDto;
import com.example.fresh.service.BlogService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/blogs")
public class BlogController {

    private final BlogService blogService;

    public BlogController(BlogService blogService) {
        this.blogService = blogService;
    }

    @PostMapping(consumes = {"multipart/form-data"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BlogDto> createBlog(
            @Valid @RequestPart("blog") BlogDto blogDto,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        blogDto.setImage(image);
        BlogDto createdBlog = blogService.createBlog(blogDto);
        return ResponseEntity.ok(createdBlog);
    }

    @GetMapping("/n/{id}")
    public ResponseEntity<BlogDto> getBlogById(@PathVariable Integer id) {
        BlogDto blogDto = blogService.getBlogById(id);
        return ResponseEntity.ok(blogDto);
    }

    @GetMapping("/n")
    public ResponseEntity<Page<BlogDto>> getAllBlogs(Pageable pageable) {
        Page<BlogDto> blogs = blogService.getAllBlogs(pageable);
        return ResponseEntity.ok(blogs);
    }

    @PutMapping(value = "/{id}", consumes = {"multipart/form-data"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BlogDto> updateBlog(
            @PathVariable Integer id,
            @Valid @RequestPart("blog") BlogDto blogDto,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        blogDto.setImage(image);
        BlogDto updatedBlog = blogService.updateBlog(id, blogDto);
        return ResponseEntity.ok(updatedBlog);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteBlog(@PathVariable Integer id) {
        blogService.deleteBlog(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/n/user/{userId}")
    public ResponseEntity<Page<BlogDto>> getBlogsByUserId(@PathVariable Long userId, Pageable pageable) {
        Page<BlogDto> blogs = blogService.getBlogsByUserId(userId, pageable);
        return ResponseEntity.ok(blogs);
    }
}