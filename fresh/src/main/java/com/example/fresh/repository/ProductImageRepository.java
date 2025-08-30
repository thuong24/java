package com.example.fresh.repository;

import com.example.fresh.entity.ProductImage;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    Optional<ProductImage> findByProductProductIdAndIsPrimaryTrue(Integer productId);
}