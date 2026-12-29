package com.deshibazar.shop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Colours, sizes and lengths are typed as comma-separated lists. */
public class ProductForm {

    @NotBlank(message = "Enter a name")
    @Size(max = 150, message = "Name can have up to 150 characters")
    private String name;

    @NotBlank(message = "Enter a description")
    @Size(max = 2000, message = "Description can have up to 2000 characters")
    private String description;

    @NotNull(message = "Choose a category")
    private Long categoryId;

    @NotNull(message = "Enter a price")
    @DecimalMin(value = "1", message = "Price must be at least 1")
    @Digits(integer = 7, fraction = 2, message = "Price can have up to 7 digits and 2 decimals")
    private BigDecimal price;

    @DecimalMin(value = "1", message = "Discount price must be at least 1")
    @Digits(integer = 7, fraction = 2, message = "Price can have up to 7 digits and 2 decimals")
    private BigDecimal discountPrice;

    @NotNull(message = "Enter the stock")
    @DecimalMin(value = "0", message = "Stock cannot be negative")
    @Digits(integer = 6, fraction = 2, message = "Stock can have up to 6 digits and 2 decimals")
    private BigDecimal stock;

    @Size(max = 60, message = "Fabric type can have up to 60 characters")
    private String fabricType;

    @Size(max = 300, message = "Colours can have up to 300 characters")
    private String colours;

    @Size(max = 200, message = "Sizes can have up to 200 characters")
    private String sizes;

    @Size(max = 200, message = "Lengths can have up to 200 characters")
    private String lengths;

    private boolean featured;

    /** Existing images that the admin ticked for removal. */
    private List<String> removeImages = new ArrayList<>();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getDiscountPrice() { return discountPrice; }
    public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }
    public BigDecimal getStock() { return stock; }
    public void setStock(BigDecimal stock) { this.stock = stock; }
    public String getFabricType() { return fabricType; }
    public void setFabricType(String fabricType) { this.fabricType = fabricType; }
    public String getColours() { return colours; }
    public void setColours(String colours) { this.colours = colours; }
    public String getSizes() { return sizes; }
    public void setSizes(String sizes) { this.sizes = sizes; }
    public String getLengths() { return lengths; }
    public void setLengths(String lengths) { this.lengths = lengths; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public List<String> getRemoveImages() { return removeImages; }
    public void setRemoveImages(List<String> removeImages) { this.removeImages = removeImages; }
}
