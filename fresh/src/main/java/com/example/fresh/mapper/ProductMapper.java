package com.example.fresh.mapper;

import com.example.fresh.dto.ProductDto;
import com.example.fresh.entity.Category;
import com.example.fresh.entity.Manufacturer;
import com.example.fresh.entity.Product;
import com.example.fresh.entity.ProductImage;
import com.example.fresh.exception.InvalidProductDataException;
import com.example.fresh.repository.CategoryRepository;
import com.example.fresh.repository.ManufacturerRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ProductMapper {

    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;

    public ProductMapper(CategoryRepository categoryRepository, ManufacturerRepository manufacturerRepository) {
        this.categoryRepository = categoryRepository;
        this.manufacturerRepository = manufacturerRepository;
    }

    public ProductDto toDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setProductId(product.getProductId());
        dto.setName(product.getName());
        dto.setCategoryId(product.getCategory() != null ? product.getCategory().getId() : null);
        dto.setManufacturerId(product.getManufacturer() != null ? product.getManufacturer().getManufacturerId() : null);
        dto.setPrice(product.getPrice());
        dto.setSalePrice(product.getSalePrice());
        dto.setWeight(product.getWeight());
        dto.setIsOrganic(product.getIsOrganic());
        dto.setCertification(product.getCertification());
        dto.setDescription(product.getDescription());
        dto.setStockQuantity(product.getStockQuantity());
        dto.setRating(product.getRating());
        dto.setReviewCount(product.getReviewCount());
        dto.setIsBestSeller(product.getIsBestSeller());
        dto.setIsDeleted(product.getIsDeleted());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());
        dto.setImageUrls(product.getImages().stream()
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList()));
        dto.setImageIds(product.getImages().stream()
                .map(ProductImage::getImageId)
                .collect(Collectors.toList()));
        return dto;
    }

    public Product toEntity(ProductDto dto) {
        Product product = new Product();
        product.setProductId(dto.getProductId());
        product.setName(dto.getName());
        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new InvalidProductDataException("Không tìm thấy danh mục với id: " + dto.getCategoryId()));
            product.setCategory(category);
        }
        if (dto.getManufacturerId() != null) {
            Manufacturer manufacturer = manufacturerRepository.findById(dto.getManufacturerId())
                    .orElseThrow(() -> new InvalidProductDataException("Không tìm thấy nhà sản xuất với id: " + dto.getManufacturerId()));
            product.setManufacturer(manufacturer);
        }
        product.setPrice(dto.getPrice());
        product.setSalePrice(dto.getSalePrice() != null ? dto.getSalePrice() : BigDecimal.ZERO);
        product.setWeight(dto.getWeight());
        product.setIsOrganic(dto.getIsOrganic());
        product.setCertification(dto.getCertification());
        product.setDescription(dto.getDescription());
        product.setStockQuantity(dto.getStockQuantity());
        product.setRating(dto.getRating() != null ? dto.getRating() : 0.0);
        product.setReviewCount(dto.getReviewCount() != null ? dto.getReviewCount() : 0);
        product.setIsBestSeller(dto.getIsBestSeller() != null ? dto.getIsBestSeller() : false);
        product.setIsDeleted(dto.getIsDeleted() != null ? dto.getIsDeleted() : true);
        product.setCreatedAt(dto.getCreatedAt() != null ? dto.getCreatedAt() : LocalDateTime.now());
        product.setUpdatedAt(dto.getUpdatedAt());
        if (dto.getImages() != null && dto.getImages().length > 0) {
            List<ProductImage> images = List.of(dto.getImages()).stream()
                    .filter(file -> !file.isEmpty())
                    .map(file -> {
                        ProductImage image = new ProductImage();
                        image.setProduct(product);
                        // imageUrl sẽ được cập nhật sau khi lưu file
                        return image;
                    }).collect(Collectors.toList());
            product.setImages(images);
        }
        return product;
    }
}