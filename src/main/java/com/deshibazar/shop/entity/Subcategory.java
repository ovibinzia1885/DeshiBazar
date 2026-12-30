package com.deshibazar.shop.entity;

import jakarta.persistence.*;

/** A type inside a category, such as Holud for panjabi or Silk for fabric. Managed by the admin. */
@Entity
@Table(name = "subcategories")
public class Subcategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = 60)
    private String name;

    protected Subcategory() {
    }

    public Subcategory(Category category, String name) {
        this.category = category;
        this.name = name;
    }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
