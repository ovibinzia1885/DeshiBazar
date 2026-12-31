package com.deshibazar.shop;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** A shop that was filled with version 1 keeps its data. */
class MigrationTest {

    @Test
    void updatesKeepProductsStockCartsAndUsers() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:migration;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Flyway.configure().dataSource(source).target("1").load().migrate();
        JdbcTemplate db = new JdbcTemplate(source);
        db.execute("insert into categories (name, slug, type, image_url) values ('Panjabi', 'panjabi', 'PANJABI', 'x'), ('Fabric', 'fabric', 'FABRIC', 'x')");
        db.execute("""
                insert into products (category_id, name, description, price, stock, fabric_type, featured, created_at) values
                (1, 'P', 'd', 100, 11, null, false, now()), (2, 'F', 'd', 100, 20.5, 'Silk', false, now()), (1, 'Plain', 'd', 100, 4, null, false, now())""");
        db.execute("insert into product_colours (product_id, position, colour) values (1, 0, 'White'), (1, 1, 'Black'), (2, 0, 'Red')");
        db.execute("insert into product_sizes (product_id, position, size_label) values (1, 0, 'S'), (1, 1, 'XL')");
        db.execute("insert into product_images (product_id, position, url) values (1, 0, '/images/products/panjabi-1-a.svg'), (1, 1, '/images/products/panjabi-1-b.svg'), (3, 0, '/uploads/x.jpg')");
        db.execute("insert into product_lengths (product_id, position, yards) values (2, 0, 2.5), (2, 1, 3)");
        db.execute("""
                insert into users (name, email, phone, address, password_hash, role, created_at)
                values ('A', 'a@b.c', '01700000000', 'Road 1', 'x', 'CUSTOMER', now())""");
        db.execute("insert into carts (user_id, updated_at) values (1, now())");
        db.execute("insert into cart_items (cart_id, product_id, colour, size_label, yards, quantity) values (1, 1, 'Black', 'XL', null, 2)");

        Flyway.configure().dataSource(source).load().migrate();

        assertThat(db.queryForObject("select sum(stock) from product_variants", BigDecimal.class)).isEqualByComparingTo("35.5");
        assertThat(db.queryForList("select stock from product_variants where product_id = 1 order by id", Integer.class)).containsExactly(5, 2, 2, 2);
        assertThat(db.queryForObject("""
                select v.colour || '/' || v.size_label from cart_items i join product_variants v on v.id = i.variant_id""", String.class))
                .isEqualTo("Black/XL (44)");
        assertThat(db.queryForObject("select s.name from products p join subcategories s on s.id = p.subcategory_id", String.class)).isEqualTo("Silk");
        assertThat(db.queryForObject("select details from addresses where default_address", String.class)).isEqualTo("Road 1");
        assertThat(db.queryForObject("select username from users", String.class)).isEqualTo("user1");
        assertThat(db.queryForList("select yards from product_lengths where product_id = 2 order by position", Double.class)).containsExactly(2.5, 3.0, 2.0, 2.25);
        // Only a product that still has its drawing gets the rendered 360 degree view.
        assertThat(db.queryForList("select url from product_spin_images order by position", String.class)).hasSize(24)
                .startsWith("/images/spin/panjabi-1-00.webp", "/images/spin/panjabi-1-01.webp").endsWith("/images/spin/panjabi-1-23.webp");
    }
}
