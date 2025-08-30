package com.example.fresh.service;

import com.example.fresh.dto.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface ProductService {
    ProductDto createProduct(ProductDto productDto);
    ProductDto getProductById(Integer id);
    List<ProductDto> getAllProducts();
    Page<ProductDto> getAllProducts(Pageable pageable);
    List<ProductDto> getBestSellers();
    ProductDto updateProduct(Integer id, ProductDto productDto, MultipartFile[] images, List<Long> imageIdsToRemove)
            throws Exception;
    void deleteProduct(Integer id);
    List<ProductDto> getNewestProducts();
}