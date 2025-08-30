package com.example.fresh.controller;

import com.example.fresh.dto.TagDto;
import com.example.fresh.dto.TagPageDto;
import com.example.fresh.dto.ProductTagDto;
import com.example.fresh.service.TagService;
import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TagDto> createTag(@Valid @RequestBody TagDto tagDto) {
        TagDto createdTag = tagService.createTag(tagDto);
        return ResponseEntity.ok(createdTag);
    }

    @GetMapping("/n/{id}")
    public ResponseEntity<TagDto> getTagById(@PathVariable Integer id) {
        TagDto tagDto = tagService.getTagById(id);
        return ResponseEntity.ok(tagDto);
    }

    @GetMapping("/n")
    public ResponseEntity<List<TagDto>> getAllTags() {
        List<TagDto> tags = tagService.getAllTags();
        return ResponseEntity.ok(tags);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TagDto> updateTag(@PathVariable Integer id, @Valid @RequestBody TagDto tagDto) {
        TagDto updatedTag = tagService.updateTag(id, tagDto);
        return ResponseEntity.ok(updatedTag);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTag(@PathVariable Integer id) {
        tagService.deleteTag(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/product-tags")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductTagDto> addProductTag(@Valid @RequestBody ProductTagDto productTagDto) {
        ProductTagDto createdProductTag = tagService.addProductTag(productTagDto);
        return ResponseEntity.ok(createdProductTag);
    }

    @DeleteMapping("/product-tags/{productId}/{tagId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeProductTag(@PathVariable Integer productId, @PathVariable Integer tagId) {
        tagService.removeProductTag(productId, tagId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/n/product/{productId}")
    public ResponseEntity<TagPageDto> getTagsByProductId(
            @PathVariable Integer productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String sort) {
        String[] sortParams = sort.split(",");
        Sort sortOrder = Sort.by(sortParams[0]);
        if (sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")) {
            sortOrder = sortOrder.descending();
        }
        Pageable pageable = PageRequest.of(page, size, sortOrder);
        TagPageDto tagPage = tagService.getTagsByProductId(productId, pageable);
        return ResponseEntity.ok(tagPage);
    }
}