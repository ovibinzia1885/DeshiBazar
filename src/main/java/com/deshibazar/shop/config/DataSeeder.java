package com.deshibazar.shop.config;

import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.repository.CategoryRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

/** Fills an empty database with categories, products and two accounts. Does nothing when categories exist. */
@Component
@ConditionalOnProperty("app.seed.enabled")
public class DataSeeder implements ApplicationRunner {

    // BCrypt hashes; the passwords are in README.md only.
    private static final String ADMIN_HASH = "$2a$10$bpAfTZTmLxlJYnq69dTeG.8T/3aOKRdkrT0uO44l21ooBPQ35GMbG";
    private static final String CUSTOMER_HASH = "$2a$10$nNmr91Y8G4zH/1IRx0uVHuMPhJTiBgHxc2pHuP8NgueietcFpeXS.";

    private static final List<String> PANJABI_SIZES = List.of("S", "M", "L", "XL", "XXL");
    private static final List<String> BELT_SIZES = List.of("32", "34", "36", "38", "40", "42");
    private static final List<BigDecimal> LENGTHS = Stream.of("2.5", "3", "3.5", "4").map(BigDecimal::new).toList();

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final UserRepository users;

    public DataSeeder(CategoryRepository categories, ProductRepository products, UserRepository users) {
        this.categories = categories;
        this.products = products;
        this.users = users;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categories.count() > 0) {
            return;
        }
        users.save(new User("Shop Admin", "admin@deshibazar.local", "01700000001", ADMIN_HASH, Role.ADMIN));
        User customer = new User("Rahim Uddin", "customer@deshibazar.local", "01700000002", CUSTOMER_HASH, Role.CUSTOMER);
        customer.setAddress("House 12, Road 5, Dhanmondi");
        users.save(customer);

        seedPanjabi(category("Panjabi", "panjabi", ProductType.PANJABI));
        seedFabric(category("Panjabi Than Kapor", "panjabi-than-kapor", ProductType.FABRIC));
        seedWallets(category("Wallet", "wallet", ProductType.WALLET));
        seedBelts(category("Belt", "belt", ProductType.BELT));
    }

    private Category category(String name, String slug, ProductType type) {
        return categories.save(new Category(name, slug, type, "/images/products/" + slug + "-1-a.svg"));
    }

    private void seedPanjabi(Category c) {
        add(c, 1, "Classic White Cotton Panjabi", 1450, 1190, 60, true, null, "White, Off White",
                "Soft combed cotton panjabi with a mandarin collar and side pockets. Comfortable for Jummah and everyday wear.");
        add(c, 2, "Royal Blue Embroidered Panjabi", 2650, 2250, 35, true, null, "Royal Blue, Black",
                "Fine thread embroidery on the collar and placket. A good choice for Eid and family events.");
        add(c, 3, "Maroon Silk Blend Panjabi", 3490, null, 25, true, null, "Maroon, Bottle Green",
                "Silk blend fabric with a gentle shine and metal buttons, made for weddings and receptions.");
        add(c, 4, "Olive Linen Casual Panjabi", 1890, null, 40, false, null, "Olive, Sand",
                "Light linen that stays cool in summer. Semi-long cut with a relaxed fit.");
        add(c, 5, "Black Jacquard Panjabi", 2990, 2590, 30, false, null, "Black, Navy",
                "Self-patterned jacquard weave with hidden buttons for a clean, formal look.");
        add(c, 6, "Mint Green Slim Fit Panjabi", 1690, 1490, 45, false, null, "Mint, Sky Blue",
                "Slim fit cotton panjabi with contrast piping on the collar and cuffs.");
        add(c, 7, "Golden Festive Panjabi", 4250, 3790, 15, false, null, "Golden, Cream",
                "Heavy front embroidery on a rich base cloth. Made for holud and wedding nights.");
        add(c, 8, "Grey Striped Office Panjabi", 1590, null, 50, false, null, "Grey, Light Blue",
                "Thin woven stripes on easy-care cotton. Neat enough for the office on Thursdays.");
        add(c, 9, "Kids at Heart Printed Panjabi", 1350, 1090, 8, false, null, "Orange, Teal",
                "Bright block print inspired by Pohela Boishakh. Colour-fast and machine washable.");
    }

    private void seedFabric(Category c) {
        add(c, 1, "Premium White Cotton Than Kapor", 320, 280, 200, true, "Cotton", "White, Off White",
                "Fine combed cotton, 45 inches wide. Smooth finish that is easy to stitch and iron.");
        add(c, 2, "Rajshahi Silk Than Kapor", 1250, 1100, 80, true, "Silk", "Golden, Maroon",
                "Pure Rajshahi silk with a natural shine, 44 inches wide. Dry clean only.");
        add(c, 3, "Irish Linen Than Kapor", 780, null, 120, false, "Linen", "Sand, Sky Blue",
                "Breathable linen with a crisp fall, 58 inches wide. Ideal for summer panjabi.");
        add(c, 4, "Egyptian Cotton Than Kapor", 550, 490, 150, false, "Cotton", "Cream, Light Blue",
                "Long-staple cotton with a very soft touch, 58 inches wide.");
        add(c, 5, "Jacquard Cotton Than Kapor", 620, null, 100, false, "Jacquard Cotton", "Black, Navy",
                "Self-design jacquard weave that needs no further embroidery, 45 inches wide.");
        add(c, 6, "Tangail Khadi Than Kapor", 380, null, 140, false, "Khadi", "Off White, Olive",
                "Handloom khadi with a natural texture, woven in Tangail, 42 inches wide.");
        add(c, 7, "Tissue Silk Than Kapor", 980, 850, 60, false, "Silk", "Cream, Mint",
                "Light tissue silk with a soft gold tone for festive panjabi, 44 inches wide.");
        add(c, 8, "Striped Voile Than Kapor", 420, 360, 9, false, "Voile", "White, Grey",
                "Thin and airy voile with a woven stripe, 45 inches wide.");
    }

    private void seedWallets(Category c) {
        add(c, 1, "Classic Bifold Leather Wallet", 1250, 990, 70, true, null, "Brown, Black",
                "Genuine cow leather with 6 card slots, 2 note compartments and a photo window.");
        add(c, 2, "Slim Card Holder Wallet", 690, null, 90, false, null, "Black, Navy",
                "Holds 8 cards and folded notes and fits easily in a front pocket.");
        add(c, 3, "Long Zipper Wallet", 1890, 1590, 40, true, null, "Dark Brown, Black",
                "Full zip closure with room for a phone, cheque book, cards and coins.");
        add(c, 4, "Trifold Leather Wallet", 1350, null, 35, false, null, "Tan, Brown",
                "Compact trifold with 9 card slots and a hidden pocket.");
        add(c, 5, "RFID Protected Wallet", 1650, 1390, 45, false, null, "Black, Grey",
                "Built-in shielding layer that helps protect contactless cards from being read.");
        add(c, 6, "Vintage Crazy Horse Wallet", 1990, null, 20, false, null, "Tan, Dark Brown",
                "Crazy horse leather that gets a deeper character with every month of use.");
        add(c, 7, "Money Clip Wallet", 850, 720, 55, false, null, "Black, Brown",
                "Slim leather wallet with a strong steel money clip inside.");
        add(c, 8, "Passport Travel Wallet", 2190, 1850, 6, false, null, "Navy, Maroon",
                "Keeps a passport, boarding pass, cards and two currencies in order.");
    }

    private void seedBelts(Category c) {
        add(c, 1, "Formal Black Leather Belt", 1150, 950, 65, true, null, "Black",
                "35 mm genuine leather belt with a brushed steel pin buckle for office wear.");
        add(c, 2, "Brown Casual Leather Belt", 1050, null, 60, false, null, "Brown, Tan",
                "38 mm belt with visible stitching that suits jeans and chinos.");
        add(c, 3, "Automatic Buckle Belt", 1390, 1190, 50, true, null, "Black, Dark Brown",
                "Ratchet buckle without holes, adjustable in small steps for a precise fit.");
        add(c, 4, "Reversible Two Tone Belt", 1590, 1350, 30, false, null, "Black, Brown",
                "Turn the buckle to change between black and brown. Two belts in one.");
        add(c, 5, "Braided Leather Belt", 1290, null, 25, false, null, "Tan, Dark Brown",
                "Hand-braided leather that can be fastened at any point.");
        add(c, 6, "Canvas Webbing Belt", 550, 450, 80, false, null, "Olive, Navy",
                "Hard-wearing cotton canvas with a metal slide buckle. Light and washable.");
        add(c, 7, "Premium Textured Belt", 1850, null, 20, false, null, "Black, Maroon",
                "Embossed texture on full leather with a polished gunmetal buckle.");
        add(c, 8, "Slim Dress Belt", 990, 850, 7, false, null, "Black, Tan",
                "Narrow 30 mm belt that sits neatly under a jacket or prince coat.");
    }

    private void add(Category category, int number, String name, int price, Integer discountPrice, int stock,
                     boolean featured, String fabricType, String colours, String description) {
        Product p = new Product();
        p.setCategory(category);
        p.setName(name);
        p.setDescription(description);
        p.setPrice(BigDecimal.valueOf(price));
        p.setDiscountPrice(discountPrice == null ? null : BigDecimal.valueOf(discountPrice));
        p.setStock(BigDecimal.valueOf(stock));
        p.setFeatured(featured);
        p.setFabricType(fabricType);
        List<String> sizes = switch (category.getType()) {
            case PANJABI -> PANJABI_SIZES;
            case BELT -> BELT_SIZES;
            case FABRIC, WALLET -> List.of();
        };
        p.replaceOptions(List.of(colours.split(", ")), sizes, category.getType().soldByYard() ? LENGTHS : List.of());
        String image = "/images/products/" + category.getSlug() + "-" + number;
        p.getImages().addAll(List.of(image + "-a.svg", image + "-b.svg"));
        products.save(p);
    }
}
