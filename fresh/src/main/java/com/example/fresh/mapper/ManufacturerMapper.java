package com.example.fresh.mapper;

import com.example.fresh.dto.ManufacturerDto;
import com.example.fresh.entity.Manufacturer;
import org.springframework.stereotype.Component;

@Component
public class ManufacturerMapper {

    public ManufacturerDto toDto(Manufacturer manufacturer) {
        ManufacturerDto dto = new ManufacturerDto();
        dto.setManufacturerId(manufacturer.getManufacturerId());
        dto.setName(manufacturer.getName());
        return dto;
    }

    public Manufacturer toEntity(ManufacturerDto dto) {
        Manufacturer manufacturer = new Manufacturer();
        manufacturer.setManufacturerId(dto.getManufacturerId());
        manufacturer.setName(dto.getName());
        return manufacturer;
    }
}