package com.example.fresh.repository;

import com.example.fresh.entity.ProductTag;
import com.example.fresh.entity.ProductTagId;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductTagRepository extends JpaRepository<ProductTag, ProductTagId> {
    Page<ProductTag> findByProductProductId(Integer productId, Pageable pageable);
    List<ProductTag> findByTagId(Integer tagId);
}