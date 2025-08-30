package com.example.fresh.mapper;

import com.example.fresh.dto.BlogDto;
import com.example.fresh.entity.Blog;
import com.example.fresh.entity.User;
import com.example.fresh.exception.InvalidBlogDataException;
import com.example.fresh.repository.IUserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class BlogMapper {

    private final IUserRepository userRepository;

    public BlogMapper(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public BlogDto toDto(Blog blog) {
        BlogDto dto = new BlogDto();
        dto.setBlogId(blog.getBlogId());
        dto.setTitle(blog.getTitle());
        dto.setContent(blog.getContent());
        dto.setImageUrl(blog.getImageUrl());
        dto.setCreatedAt(blog.getCreatedAt());
        dto.setUserId(blog.getUser() != null ? blog.getUser().getId() : null);
        dto.setCommentCount(blog.getCommentCount());
        return dto;
    }

    public Blog toEntity(BlogDto dto) {
        Blog blog = new Blog();
        blog.setBlogId(dto.getBlogId());
        blog.setTitle(dto.getTitle());
        blog.setContent(dto.getContent());
        blog.setImageUrl(dto.getImageUrl());
        blog.setCreatedAt(dto.getCreatedAt() != null ? dto.getCreatedAt() : LocalDate.now());
        blog.setCommentCount(dto.getCommentCount() != null ? dto.getCommentCount() : 0);
        if (dto.getUserId() != null) {
            User user = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new InvalidBlogDataException("Không tìm thấy người dùng với id: " + dto.getUserId()));
            blog.setUser(user);
        }
        return blog;
    }
}