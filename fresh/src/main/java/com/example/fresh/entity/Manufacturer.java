package com.example.fresh.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "Manufacturers")
@Data
public class Manufacturer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer manufacturerId;

    @Column(nullable = false, length = 100, unique = true)
    private String name;
}