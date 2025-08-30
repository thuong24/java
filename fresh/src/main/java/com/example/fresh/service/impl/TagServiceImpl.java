package com.example.fresh.service.impl;

import com.example.fresh.dto.TagDto;
import com.example.fresh.dto.TagPageDto;
import com.example.fresh.dto.ProductTagDto;
import com.example.fresh.entity.Product;
import com.example.fresh.entity.ProductTag;
import com.example.fresh.entity.ProductTagId;
import com.example.fresh.entity.Tag;
import com.example.fresh.exception.InvalidTagDataException;
import com.example.fresh.exception.ProductNotFoundException;
import com.example.fresh.exception.TagNotFoundException;
import com.example.fresh.mapper.TagMapper;
import com.example.fresh.repository.ProductRepository;
import com.example.fresh.repository.ProductTagRepository;
import com.example.fresh.repository.TagRepository;
import com.example.fresh.service.TagService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TagServiceImpl implements TagService {

    private final TagRepository tagRepository;
    private final ProductTagRepository productTagRepository;
    private final ProductRepository productRepository;
    private final TagMapper tagMapper;

    public TagServiceImpl(TagRepository tagRepository, ProductTagRepository productTagRepository,
                          ProductRepository productRepository, TagMapper tagMapper) {
        this.tagRepository = tagRepository;
        this.productTagRepository = productTagRepository;
        this.productRepository = productRepository;
        this.tagMapper = tagMapper;
    }

    @Override
    public TagDto createTag(TagDto tagDto) {
        validateTagData(tagDto);
        try {
            Tag tag = tagMapper.toEntity(tagDto);
            Tag savedTag = tagRepository.save(tag);
            return tagMapper.toDto(savedTag);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidTagDataException("Tên tag đã tồn tại");
        }
    }

    @Override
    public TagDto getTagById(Integer id) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() -> new TagNotFoundException(id));
        return tagMapper.toDto(tag);
    }

    @Override
    public List<TagDto> getAllTags() {
        return tagRepository.findAll()
                .stream()
                .map(tagMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public TagDto updateTag(Integer id, TagDto tagDto) {
        Tag existingTag = tagRepository.findById(id)
                .orElseThrow(() -> new TagNotFoundException(id));
        validateTagData(tagDto);
        try {
            Tag updatedTag = tagMapper.toEntity(tagDto);
            updatedTag.setId(id);
            Tag savedTag = tagRepository.save(updatedTag);
            return tagMapper.toDto(savedTag);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidTagDataException("Tên tag đã tồn tại");
        }
    }

    @Override
    public void deleteTag(Integer id) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() -> new TagNotFoundException(id));
        productTagRepository.deleteAll(productTagRepository.findByTagId(id));
        tagRepository.delete(tag);
    }

    @Override
    public ProductTagDto addProductTag(ProductTagDto productTagDto) {
        Product product = productRepository.findById(productTagDto.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(productTagDto.getProductId()));
        Tag tag = tagRepository.findById(productTagDto.getTagId())
                .orElseThrow(() -> new TagNotFoundException(productTagDto.getTagId()));
        ProductTag productTag = tagMapper.toProductTagEntity(productTagDto);
        productTag.setProduct(product);
        productTag.setTag(tag);
        try {
            ProductTag savedProductTag = productTagRepository.save(productTag);
            return tagMapper.toProductTagDto(savedProductTag);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidTagDataException("Quan hệ giữa sản phẩm và tag đã tồn tại");
        }
    }

    @Override
    public void removeProductTag(Integer productId, Integer tagId) {
        ProductTag productTag = productTagRepository.findById(new ProductTagId(productId, tagId))
                .orElseThrow(() -> new InvalidTagDataException("Không tìm thấy quan hệ giữa sản phẩm và tag"));
        productTagRepository.delete(productTag);
    }

    @Override
    public TagPageDto getTagsByProductId(Integer productId, Pageable pageable) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        Page<ProductTag> productTagPage = productTagRepository.findByProductProductId(productId, pageable);
        List<TagDto> tagDtos = productTagPage.getContent()
                .stream()
                .map(productTag -> tagMapper.toDto(productTag.getTag()))
                .collect(Collectors.toList());
        return new TagPageDto(
                tagDtos,
                productTagPage.getNumber(),
                productTagPage.getTotalElements(),
                productTagPage.getTotalPages(),
                productTagPage.getSize()
        );
    }

    private void validateTagData(TagDto tagDto) {
        if (tagDto.getName() == null || tagDto.getName().trim().isEmpty()) {
            throw new InvalidTagDataException("Tên tag không được để trống");
        }
    }
}