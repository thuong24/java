package com.example.fresh.service.impl;

import com.example.fresh.dto.ManufacturerDto;
import com.example.fresh.entity.Manufacturer;
import com.example.fresh.exception.InvalidManufacturerDataException;
import com.example.fresh.exception.ManufacturerNotFoundException;
import com.example.fresh.mapper.ManufacturerMapper;
import com.example.fresh.repository.ManufacturerRepository;
import com.example.fresh.service.ManufacturerService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ManufacturerServiceImpl implements ManufacturerService {

    private final ManufacturerRepository manufacturerRepository;
    private final ManufacturerMapper manufacturerMapper;

    public ManufacturerServiceImpl(ManufacturerRepository manufacturerRepository, ManufacturerMapper manufacturerMapper) {
        this.manufacturerRepository = manufacturerRepository;
        this.manufacturerMapper = manufacturerMapper;
    }

    @Override
    public ManufacturerDto createManufacturer(ManufacturerDto manufacturerDto) {
        validateManufacturerData(manufacturerDto);
        try {
            Manufacturer manufacturer = manufacturerMapper.toEntity(manufacturerDto);
            Manufacturer savedManufacturer = manufacturerRepository.save(manufacturer);
            return manufacturerMapper.toDto(savedManufacturer);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidManufacturerDataException("Tên nhà sản xuất đã tồn tại");
        }
    }

    @Override
    public ManufacturerDto getManufacturerById(Integer id) {
        Manufacturer manufacturer = manufacturerRepository.findById(id)
                .orElseThrow(() -> new ManufacturerNotFoundException(id));
        return manufacturerMapper.toDto(manufacturer);
    }

    @Override
    public List<ManufacturerDto> getAllManufacturers() {
        return manufacturerRepository.findAll()
                .stream()
                .map(manufacturerMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public ManufacturerDto updateManufacturer(Integer id, ManufacturerDto manufacturerDto) {
        Manufacturer existingManufacturer = manufacturerRepository.findById(id)
                .orElseThrow(() -> new ManufacturerNotFoundException(id));
        validateManufacturerData(manufacturerDto);
        try {
            Manufacturer updatedManufacturer = manufacturerMapper.toEntity(manufacturerDto);
            updatedManufacturer.setManufacturerId(id);
            Manufacturer savedManufacturer = manufacturerRepository.save(updatedManufacturer);
            return manufacturerMapper.toDto(savedManufacturer);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidManufacturerDataException("Tên nhà sản xuất đã tồn tại");
        }
    }

    @Override
    public void deleteManufacturer(Integer id) {
        Manufacturer manufacturer = manufacturerRepository.findById(id)
                .orElseThrow(() -> new ManufacturerNotFoundException(id));
        manufacturerRepository.delete(manufacturer);
    }

    private void validateManufacturerData(ManufacturerDto manufacturerDto) {
        if (manufacturerDto.getName() == null || manufacturerDto.getName().trim().isEmpty()) {
            throw new InvalidManufacturerDataException("Tên nhà sản xuất không được để trống");
        }
    }
}