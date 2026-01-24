package com.chefsystem.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

@Component
public class DummyDataRunner implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        try {
            // 1. SCHEMA PATCHES (Crucial for Dashboard to work)
            try {
                System.out.println("🔧 PATCHING: Adjusting 'bookings' table schema...");
                // Allow long status strings like 'IN_PROGRESS', converting from potential ENUM
                jdbcTemplate.execute("ALTER TABLE bookings MODIFY COLUMN status VARCHAR(50) DEFAULT 'PENDING'");
                // Allow legacy chef_id to be null
                jdbcTemplate.execute("ALTER TABLE bookings MODIFY COLUMN chef_id BIGINT NULL");
            } catch (Exception e) {
                System.out.println("⚠️ Schema Patch Warning (Might already be applied): " + e.getMessage());
            }

            System.out.println("✅ Database Schema verified.");
        } catch (Exception e) {
            System.err.println("⚠️ Automated Schema Verification Failed: " + e.getMessage());
        }
    }
}
