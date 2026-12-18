package com.skillbridge;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

public class MigrationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    private Long insertCategory(String name) {
        // le suffixe évite le conflit avec le catalogue inséré par la migration V20
        return jdbc.queryForObject("insert into categories (name) values (?) returning id",
                Long.class,
                name + "-" + java.util.UUID.randomUUID());
    }
}
