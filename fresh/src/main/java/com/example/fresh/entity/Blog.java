package com.example.fresh.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "Blogs")
@Data
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer blogId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(length = 255)
    private String imageUrl;

    @Column
    private LocalDate createdAt;

    @ManyToOne
    @JoinColumn(name = "UserID", nullable = true)
    private User user;

    @Column
    private Integer commentCount = 0;
}
