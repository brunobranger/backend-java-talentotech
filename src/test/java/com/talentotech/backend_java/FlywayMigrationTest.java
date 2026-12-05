package com.talentotech.backend_java;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * Verifica que las migraciones Flyway se apliquen completas sobre una base vacía.
 * Usa H2 en modo MySQL para no depender de Docker.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:flywaytest;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true"
})
class FlywayMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationsCreateCartAndOrderTables() {
        Integer tables = jdbcTemplate.queryForObject("""
                select count(*)
                  from information_schema.tables
                 where table_name in ('CARTS', 'CART_ITEMS', 'ORDERS', 'ORDER_ITEMS')
                """, Integer.class);

        assertEquals(4, tables);
    }

    @Test
    void migrationsAddProductVersionColumn() {
        Integer columns = jdbcTemplate.queryForObject("""
                select count(*)
                  from information_schema.columns
                 where table_name = 'PRODUCTS'
                   and column_name = 'VERSION'
                """, Integer.class);

        assertEquals(1, columns);
    }

    @Test
    void migrationsCreateUserPaymentAndShipmentTables() {
        Integer tables = jdbcTemplate.queryForObject("""
                select count(*)
                  from information_schema.tables
                 where table_schema = 'PUBLIC'
                   and table_name in ('USERS', 'PAYMENTS', 'SHIPMENTS')
                """, Integer.class);

        assertEquals(3, tables);
    }

    @Test
    void migrationsAddUserColumnsToCartsAndOrders() {
        Integer columns = jdbcTemplate.queryForObject("""
                select count(*)
                  from information_schema.columns
                 where table_schema = 'PUBLIC'
                   and ((table_name = 'CARTS' and column_name = 'USER_ID')
                    or (table_name = 'ORDERS' and column_name = 'USER_ID'))
                """, Integer.class);

        assertEquals(2, columns);
    }
}
