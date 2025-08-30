package com.example.fresh.service.impl;

import com.example.fresh.dto.ProductDto;
import com.example.fresh.entity.Product;
import com.example.fresh.entity.ProductImage;
import com.example.fresh.exception.InvalidProductDataException;
import com.example.fresh.exception.ProductNotFoundException;
import com.example.fresh.mapper.ProductMapper;
import com.example.fresh.repository.CategoryRepository;
import com.example.fresh.repository.ManufacturerRepository;
import com.example.fresh.repository.ProductRepository;
import com.example.fresh.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final String UPLOAD_DIR = "D:\\Desktop\\fresh\\uploads\\";

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;

    public ProductServiceImpl(ProductRepository productRepository, ProductMapper productMapper,
                              CategoryRepository categoryRepository, ManufacturerRepository manufacturerRepository) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.categoryRepository = categoryRepository;
        this.manufacturerRepository = manufacturerRepository;
    }

    @Override
    public ProductDto createProduct(ProductDto productDto) {
        validateProductData(productDto);
        Product product = productMapper.toEntity(productDto);
        if (productDto.getImages() != null && productDto.getImages().length > 0) {
            List<ProductImage> images = saveImages(product, productDto.getImages());
            product.setImages(images);
        }
        Product savedProduct = productRepository.save(product);
        return productMapper.toDto(savedProduct);
    }

    @Override
    public ProductDto getProductById(Integer id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return productMapper.toDto(product);
    }
    @Override
    public List<ProductDto> getAllProducts() {
        return productRepository.findByIsDeletedFalse()
                .stream()
                .map(productMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public Page<ProductDto> getAllProducts(Pageable pageable) {
        return productRepository.findByIsDeletedFalse(pageable)
                .map(productMapper::toDto);
    }

    @Override
    public List<ProductDto> getBestSellers() {
        return productRepository.findByIsBestSellerTrueAndIsDeletedFalse()
                .stream()
                .map(productMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductDto> getNewestProducts() {
        return productRepository.findTop12ByIsDeletedFalseOrderByCreatedAtDesc()
                .stream()
                .map(productMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public ProductDto updateProduct(Integer id, ProductDto productDto, MultipartFile[] images, List<Long> imageIdsToRemove) 
            throws Exception {
        // Kiểm tra sản phẩm có tồn tại không
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        validateProductData(productDto);

        // Chuyển đổi ProductDto thành entity
        Product updatedProduct = productMapper.toEntity(productDto);
        updatedProduct.setProductId(id);
        updatedProduct.setCreatedAt(existingProduct.getCreatedAt());

        // Lấy danh sách ảnh hiện tại từ sản phẩm hiện có
        List<ProductImage> currentImages = new ArrayList<>(existingProduct.getImages());

        // Xử lý xóa ảnh dựa trên imageIdsToRemove
        if (imageIdsToRemove != null && !imageIdsToRemove.isEmpty()) {
            List<ProductImage> imagesToRemove = currentImages.stream()
                    .filter(image -> imageIdsToRemove.contains(image.getImageId()))
                    .collect(Collectors.toList());

            if (!imagesToRemove.isEmpty()) {
                currentImages.removeAll(imagesToRemove);
                // Xóa file trên server
                imagesToRemove.forEach(image -> {
                    String filePath = UPLOAD_DIR + image.getImageUrl().replace("/uploads/", "");
                    File file = new File(filePath);
                    if (file.exists()) {
                        if (file.delete()) {
                            System.out.println("Deleted file: " + file.getAbsolutePath());
                        } else {
                            System.err.println("Failed to delete file: " + file.getAbsolutePath());
                        }
                    }
                });
            }
        }

        // Thêm ảnh mới nếu có
        if (images != null && images.length > 0) {
            List<ProductImage> newImages = saveImages(updatedProduct, images);
            currentImages.addAll(newImages); // Thêm ảnh mới vào danh sách hiện tại
        }

        // Cập nhật danh sách ảnh cho sản phẩm (giữ lại tất cả ảnh không bị xóa)
        updatedProduct.setImages(currentImages);

        // Lưu sản phẩm
        Product savedProduct = productRepository.save(updatedProduct);
        return productMapper.toDto(savedProduct);
    }


    @Override
    public void deleteProduct(Integer id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        product.setIsDeleted(true);
        productRepository.save(product);
    }

    private List<ProductImage> saveImages(Product product, MultipartFile[] images) {
        List<ProductImage> newImages = new ArrayList<>();
        for (MultipartFile image : images) {
            if (!image.isEmpty()) {
                try {
                    String fileName = UUID.randomUUID().toString() + "_" + image.getOriginalFilename();
                    File file = new File(UPLOAD_DIR + fileName);
                    image.transferTo(file);
                    String imageUrl = "/uploads/" + fileName;

                    ProductImage productImage = new ProductImage();
                    productImage.setProduct(product);
                    productImage.setImageUrl(imageUrl);
                    productImage.setIsPrimary(newImages.isEmpty()); // Ảnh đầu tiên là primary
                    productImage.setCreatedAt(LocalDateTime.now());
                    newImages.add(productImage);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return newImages;
    }

    private void validateProductData(ProductDto productDto) {
        if (productDto.getPrice() != null && productDto.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductDataException("Giá sản phẩm phải lớn hơn 0");
        }
        if (productDto.getWeight() != null && productDto.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductDataException("Khối lượng sản phẩm phải lớn hơn 0");
        }
        if (productDto.getStockQuantity() != null && productDto.getStockQuantity() < 0) {
            throw new InvalidProductDataException("Số lượng tồn kho không được âm");
        }
        if (productDto.getCategoryId() != null && !categoryRepository.existsById(productDto.getCategoryId())) {
            throw new InvalidProductDataException("Không tìm thấy danh mục với id: " + productDto.getCategoryId());
        }
        if (productDto.getManufacturerId() != null && !manufacturerRepository.existsById(productDto.getManufacturerId())) {
            throw new InvalidProductDataException("Không tìm thấy nhà sản xuất với id: " + productDto.getManufacturerId());
        }
        if (productDto.getImages() != null && productDto.getImages().length > 0) {
            for (MultipartFile file : productDto.getImages()) {
                if (!file.isEmpty() && !isImageFile(file)) {
                    throw new InvalidProductDataException("File không phải định dạng hình ảnh hợp lệ");
                }
            }
        }
    }

    private boolean isImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }
}