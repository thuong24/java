package com.example.fresh.mapper;

import com.example.fresh.dto.TagDto;
import com.example.fresh.dto.ProductTagDto;
import com.example.fresh.entity.Tag;
import com.example.fresh.entity.ProductTag;
import com.example.fresh.entity.ProductTagId;
import org.springframework.stereotype.Component;

@Component
public class TagMapper {

    public TagDto toDto(Tag tag) {
        TagDto dto = new TagDto();
        dto.setId(tag.getId());
        dto.setName(tag.getName());
        return dto;
    }

    public Tag toEntity(TagDto dto) {
        Tag tag = new Tag();
        tag.setId(dto.getId());
        tag.setName(dto.getName());
        return tag;
    }

    public ProductTagDto toProductTagDto(ProductTag productTag) {
        ProductTagDto dto = new ProductTagDto();
        dto.setProductId(productTag.getId().getProductId());
        dto.setTagId(productTag.getId().getTagId());
        return dto;
    }

    public ProductTag toProductTagEntity(ProductTagDto dto) {
        ProductTag productTag = new ProductTag();
        productTag.setId(new ProductTagId(dto.getProductId(), dto.getTagId()));
        return productTag;
    }
}