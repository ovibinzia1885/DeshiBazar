package com.deshibazar.shop.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductType type;

    @Column(nullable = false)
    private String imageUrl;

    protected Category() {
    }

    public Category(String name, String slug, ProductType type, String imageUrl) {
        this.name = name;
        this.slug = slug;
        this.type = type;
        this.imageUrl = imageUrl;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public ProductType getType() { return type; }
    public String getImageUrl() { return imageUrl; }
}
