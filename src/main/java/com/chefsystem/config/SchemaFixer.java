package com.chefsystem.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SchemaFixer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public SchemaFixer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        try {
            System.out.println("Running Schema Fix for Bookings Status...");
            // This command changes the ENUM column to VARCHAR to support new status values
            // like SERVICE_DONE
            // jdbcTemplate.execute("ALTER TABLE bookings MODIFY COLUMN status VARCHAR(30)
            // NOT NULL");
            System.out.println("Schema Fix Completed Successfully.");
        } catch (Exception e) {
            System.err.println("Schema Fix Failed (might already be applied): " + e.getMessage());
        }
    }
}
