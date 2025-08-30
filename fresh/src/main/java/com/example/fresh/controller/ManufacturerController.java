package com.example.fresh.controller;

import com.example.fresh.dto.ManufacturerDto;
import com.example.fresh.service.ManufacturerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/manufacturers")
public class ManufacturerController {

    private final ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ManufacturerDto> createManufacturer(@Valid @RequestBody ManufacturerDto manufacturerDto) {
        ManufacturerDto createdManufacturer = manufacturerService.createManufacturer(manufacturerDto);
        return ResponseEntity.ok(createdManufacturer);
    }

    @GetMapping("/n/{id}")
    public ResponseEntity<ManufacturerDto> getManufacturerById(@PathVariable Integer id) {
        ManufacturerDto manufacturerDto = manufacturerService.getManufacturerById(id);
        return ResponseEntity.ok(manufacturerDto);
    }

    @GetMapping("/n")
    public ResponseEntity<List<ManufacturerDto>> getAllManufacturers() {
        List<ManufacturerDto> manufacturers = manufacturerService.getAllManufacturers();
        return ResponseEntity.ok(manufacturers);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ManufacturerDto> updateManufacturer(@PathVariable Integer id, @Valid @RequestBody ManufacturerDto manufacturerDto) {
        ManufacturerDto updatedManufacturer = manufacturerService.updateManufacturer(id, manufacturerDto);
        return ResponseEntity.ok(updatedManufacturer);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteManufacturer(@PathVariable Integer id) {
        manufacturerService.deleteManufacturer(id);
        return ResponseEntity.noContent().build();
    }
}