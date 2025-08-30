package com.example.fresh.service;

import com.example.fresh.dto.ManufacturerDto;

import java.util.List;

public interface ManufacturerService {
    ManufacturerDto createManufacturer(ManufacturerDto manufacturerDto);
    ManufacturerDto getManufacturerById(Integer id);
    List<ManufacturerDto> getAllManufacturers();
    ManufacturerDto updateManufacturer(Integer id, ManufacturerDto manufacturerDto);
    void deleteManufacturer(Integer id);
}