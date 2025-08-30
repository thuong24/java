package com.example.fresh.service;

import com.example.fresh.dto.TagDto;
import com.example.fresh.dto.TagPageDto;
import com.example.fresh.dto.ProductTagDto;

import java.util.List;

import org.springframework.data.domain.Pageable;

public interface TagService {
    TagDto createTag(TagDto tagDto);
    TagDto getTagById(Integer id);
    List<TagDto> getAllTags();
    TagDto updateTag(Integer id, TagDto tagDto);
    void deleteTag(Integer id);
    ProductTagDto addProductTag(ProductTagDto productTagDto);
    void removeProductTag(Integer productId, Integer tagId);
    // List<TagDto> getTagsByProductId(Integer productId);
    TagPageDto getTagsByProductId(Integer productId, Pageable pageable);
}