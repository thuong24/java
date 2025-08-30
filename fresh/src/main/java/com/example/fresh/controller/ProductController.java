package com.example.fresh.controller;

import com.example.fresh.dto.ProductDto;
import com.example.fresh.exception.ProductNotFoundException;
import com.example.fresh.service.ProductService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping(consumes = {"multipart/form-data"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDto> createProduct(
            @Valid @RequestPart("product") ProductDto productDto,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        productDto.setImages(images);
        ProductDto createdProduct = productService.createProduct(productDto);
        return ResponseEntity.ok(createdProduct);
    }

    @GetMapping("/n/{id}")
    public ResponseEntity<ProductDto> getProductById(@PathVariable Integer id) {
        ProductDto productDto = productService.getProductById(id);
        return ResponseEntity.ok(productDto);
    }

    @GetMapping("/n")
    public ResponseEntity<Map<String, Object>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "productId,asc") String sort) {
        Sort.Direction direction = sort.endsWith(",desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = sort.split(",")[0];
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Page<ProductDto> productPage = productService.getAllProducts(pageable);
        return ResponseEntity.ok(createPageResponse(productPage));
    }
    @GetMapping("/n/all")
    public ResponseEntity<List<ProductDto>> getAllProducts() {
        List<ProductDto> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/n/bestsellers")
    public ResponseEntity<List<ProductDto>> getBestSellers() {
            List<ProductDto> products = productService.getBestSellers();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/n/new")
    public ResponseEntity<List<ProductDto>> getNewestProducts() {
            List<ProductDto> products = productService.getNewestProducts();
        return ResponseEntity.ok(products);
    }

    @PutMapping(value = "/{id}", consumes = {"multipart/form-data", "application/json"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDto> updateProduct(
            @PathVariable Integer id,
            @Valid @RequestPart("product") ProductDto productDto,
            @RequestPart(value = "images", required = false) MultipartFile[] images,
            @RequestPart(value = "imageIdsToRemoveJson", required = false) String imageIdsToRemoveJson) {
        // Parse danh sách ID cần xóa từ JSON
        List<Long> imageIdsToRemove = parseImageIdsToRemove(imageIdsToRemoveJson);

        try {
            ProductDto updatedProduct = productService.updateProduct(id, productDto, images, imageIdsToRemove);
            return ResponseEntity.ok(updatedProduct);
        } catch (ProductNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            System.err.println("Error updating product: " + e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }
    private List<Long> parseImageIdsToRemove(String imageIdsToRemoveJson) {
        if (imageIdsToRemoveJson == null || imageIdsToRemoveJson.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return new ObjectMapper().readValue(imageIdsToRemoveJson, new TypeReference<List<Long>>() {});
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing imageIdsToRemoveJson: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    private Map<String, Object> createPageResponse(Page<ProductDto> productPage) {
        Map<String, Object> response = new HashMap<>();
        response.put("products", productPage.getContent());
        response.put("currentPage", productPage.getNumber());
        response.put("totalItems", productPage.getTotalElements());
        response.put("totalPages", productPage.getTotalPages());
        response.put("pageSize", productPage.getSize());
        return response;
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProduct(@PathVariable Integer id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}