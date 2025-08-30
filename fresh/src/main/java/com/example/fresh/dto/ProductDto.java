package com.example.fresh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductDto {
    private Integer productId;

    @NotBlank(message = "Tên sản phẩm là bắt buộc")
    private String name;

    private Integer categoryId;
    private Integer manufacturerId;

    @NotNull(message = "Giá sản phẩm là bắt buộc")
    @Positive(message = "Giá sản phẩm phải lớn hơn 0")
    private BigDecimal price;

    private BigDecimal salePrice;

    @NotNull(message = "Khối lượng là bắt buộc")
    @Positive(message = "Khối lượng phải lớn hơn 0")
    private BigDecimal weight;

    @NotNull(message = "Trạng thái hữu cơ là bắt buộc")
    private Boolean isOrganic;

    private String certification;
    private String description;

    @NotNull(message = "Số lượng tồn kho là bắt buộc")
    @Positive(message = "Số lượng tồn kho phải lớn hơn 0")
    private Integer stockQuantity;

    private Double rating;

    private Integer reviewCount;

    private Boolean isBestSeller;
    private Boolean isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> imageUrls;
    private List<Long> imageIds;
    private MultipartFile[] images;
}