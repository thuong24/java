package com.example.fresh.service.impl;

import com.example.fresh.dto.BlogDto;
import com.example.fresh.entity.Blog;
import com.example.fresh.exception.BlogNotFoundException;
import com.example.fresh.exception.InvalidBlogDataException;
import com.example.fresh.mapper.BlogMapper;
import com.example.fresh.repository.BlogRepository;
import com.example.fresh.service.BlogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class BlogServiceImpl implements BlogService {

    private static final String UPLOAD_DIR = "D:\\Desktop\\fresh\\uploads\\";

    private final BlogRepository blogRepository;
    private final BlogMapper blogMapper;

    public BlogServiceImpl(BlogRepository blogRepository, BlogMapper blogMapper) {
        this.blogRepository = blogRepository;
        this.blogMapper = blogMapper;
    }

    @Override
    public BlogDto createBlog(BlogDto blogDto) {
        validateBlogData(blogDto);
        Blog blog = blogMapper.toEntity(blogDto);
        blog.setCreatedAt(LocalDate.now());
        blog.setCommentCount(0);

        // Xử lý upload ảnh
        if (blogDto.getImage() != null && !blogDto.getImage().isEmpty()) {
            String imageUrl = saveImage(blog, blogDto.getImage());
            blog.setImageUrl(imageUrl);
        }

        Blog savedBlog = blogRepository.save(blog);
        return blogMapper.toDto(savedBlog);
    }

    @Override
    public BlogDto getBlogById(Integer id) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new BlogNotFoundException(id));
        return blogMapper.toDto(blog);
    }

    @Override
    public Page<BlogDto> getAllBlogs(Pageable pageable) {
        return blogRepository.findAll(pageable)
                .map(blogMapper::toDto);
    }

    @Override
    public BlogDto updateBlog(Integer id, BlogDto blogDto) {
        Blog existingBlog = blogRepository.findById(id)
                .orElseThrow(() -> new BlogNotFoundException(id));
        validateBlogData(blogDto);
        Blog updatedBlog = blogMapper.toEntity(blogDto);
        updatedBlog.setBlogId(id);
        updatedBlog.setCreatedAt(existingBlog.getCreatedAt());
        updatedBlog.setCommentCount(existingBlog.getCommentCount());

        // Xử lý upload ảnh mới
        if (blogDto.getImage() != null && !blogDto.getImage().isEmpty()) {
            // Xóa ảnh cũ nếu có
            if (existingBlog.getImageUrl() != null) {
                deleteImage(existingBlog.getImageUrl());
            }
            // Lưu ảnh mới
            String imageUrl = saveImage(updatedBlog, blogDto.getImage());
            updatedBlog.setImageUrl(imageUrl);
        } else {
            // Giữ ảnh cũ nếu không có ảnh mới
            updatedBlog.setImageUrl(existingBlog.getImageUrl());
        }

        Blog savedBlog = blogRepository.save(updatedBlog);
        return blogMapper.toDto(savedBlog);
    }

    @Override
    public void deleteBlog(Integer id) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new BlogNotFoundException(id));
        // Xóa ảnh trên server nếu có
        if (blog.getImageUrl() != null) {
            deleteImage(blog.getImageUrl());
        }
        blogRepository.delete(blog);
    }

    @Override
    public Page<BlogDto> getBlogsByUserId(Long userId, Pageable pageable) {
        return blogRepository.findByUserId(userId, pageable)
                .map(blogMapper::toDto);
    }

    private void validateBlogData(BlogDto blogDto) {
        if (blogDto.getTitle() == null || blogDto.getTitle().trim().isEmpty()) {
            throw new InvalidBlogDataException("Tiêu đề bài viết không được để trống");
        }
        if (blogDto.getContent() == null || blogDto.getContent().trim().isEmpty()) {
            throw new InvalidBlogDataException("Nội dung bài viết không được để trống");
        }
        if (blogDto.getImage() != null && !blogDto.getImage().isEmpty() && !isImageFile(blogDto.getImage())) {
            throw new InvalidBlogDataException("File không phải định dạng hình ảnh hợp lệ");
        }
    }

    private String saveImage(Blog blog, MultipartFile image) {
        try {
            String fileName = UUID.randomUUID().toString() + "_" + image.getOriginalFilename();
            File file = new File(UPLOAD_DIR + fileName);
            image.transferTo(file);
            return "/uploads/" + fileName;
        } catch (IOException e) {
            throw new RuntimeException("Lỗi khi lưu ảnh: " + e.getMessage());
        }
    }

    private void deleteImage(String imageUrl) {
        String filePath = UPLOAD_DIR + imageUrl.replace("/uploads/", "");
        File file = new File(filePath);
        if (file.exists()) {
            if (file.delete()) {
                System.out.println("Deleted file: " + file.getAbsolutePath());
            } else {
                System.err.println("Failed to delete file: " + file.getAbsolutePath());
            }
        }
    }

    private boolean isImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }
}