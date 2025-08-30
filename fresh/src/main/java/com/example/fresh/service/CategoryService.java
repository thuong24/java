package com.example.fresh.service;

import com.example.fresh.dto.CategoryDto;

import java.util.List;

public interface CategoryService {
    CategoryDto createCategory(CategoryDto categoryDto);
    CategoryDto getCategoryById(Integer id);
    List<CategoryDto> getAllCategories();
    List<CategoryDto> getTopLevelCategories();
    CategoryDto updateCategory(Integer id, CategoryDto categoryDto);
    void deleteCategory(Integer id);
}