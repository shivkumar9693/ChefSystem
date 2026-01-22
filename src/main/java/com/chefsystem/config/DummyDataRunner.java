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

            // 2. CHECK & INJECT DUMMY CUSTOMER
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE email = 'customer@test.com'",
                    Integer.class);
            if (count != null && count == 0) {
                System.out.println("🌱 Injecting Dummy Customer...");
                jdbcTemplate.execute(
                        "INSERT INTO users (id, email, password, full_name, role, enabled, status, verification_status, created_at, updated_at) "
                                +
                                "VALUES (101, 'customer@test.com', '$2a$10$DUMMYQueries...', 'John Doe', 'CUSTOMER', 1, 'ACTIVE', 'VERIFIED', NOW(), NOW())");

                // Legacy Chef Table Population (Prevent FK failure)
                System.out.println("🌱 Injecting Legacy Chef (ID 1) for compatibility...");
                try {
                    jdbcTemplate.execute(
                            "INSERT IGNORE INTO chefs (id, user_id, status, rating, total_bookings, total_earnings, created_at, updated_at) "
                                    +
                                    "VALUES (1, 101, 'APPROVED', 5.0, 0, 0.00, NOW(), NOW())");
                } catch (Exception ignored) {
                }

                System.out.println("🌱 Injecting Dummy Bookings...");

                // Upcoming
                jdbcTemplate.execute(
                        "INSERT INTO bookings (amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, chef_id, created_at, updated_at) "
                                +
                                "VALUES (2500.00, 250.00, DATE_ADD(NOW(), INTERVAL 2 DAY), 'PENDING', 'Italian', 101, 1, 1, NOW(), NOW())");

                // Past
                jdbcTemplate.execute(
                        "INSERT INTO bookings (amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, chef_id, created_at, updated_at) "
                                +
                                "VALUES (5000.00, 500.00, DATE_SUB(NOW(), INTERVAL 5 DAY), 'COMPLETED', 'Indian Feast', 101, 1, 1, DATE_SUB(NOW(), INTERVAL 10 DAY), NOW())");

                System.out.println("✅ Dummy Data Injected Successfully!");
            } else {
                System.out.println("ℹ️ Dummy Customer already exists.");
            }

            // 3. SELF-HEALING: LINK BOOKINGS TO ACTUAL CHEF
            try {
                // Find ID for shivkumarthakur9693@gmail.com
                Long actualChefId = jdbcTemplate.queryForObject(
                        "SELECT id FROM chef_accounts WHERE email = 'shivkumarthakur9693@gmail.com'", Long.class);

                if (actualChefId != null) {
                    // Reassign ALL dummy bookings to this ID
                    int updated = jdbcTemplate.update("UPDATE bookings SET chef_account_id = ? WHERE user_id = 101",
                            actualChefId);
                    if (updated > 0) {
                        System.out.println("🔧 FIXED: Linked " + updated + " bookings to Chef ID " + actualChefId
                                + " (shivkumarthakur9693@gmail.com)");
                    } else {
                        // Check pending bookings
                        Integer pending = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM bookings WHERE chef_account_id = ? AND status = 'PENDING'",
                                Integer.class, actualChefId);
                        if (pending == 0) {
                            System.out.println("⚠️ NO PENDING BOOKINGS found for you. Force inserting new booking.");
                            jdbcTemplate.update(
                                    "INSERT INTO bookings (amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, chef_id, created_at, updated_at) "
                                            +
                                            "VALUES (3300.00, 300.00, DATE_ADD(NOW(), INTERVAL 1 DAY), 'PENDING', 'Spicy Thai', 101, ?, 1, NOW(), NOW())",
                                    actualChefId);
                            System.out.println("🔧 FORCE INSERTED new booking for Chef ID " + actualChefId);
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println("⚠️ Could not link bookings: " + ex.getMessage());
            }
        } catch (Exception e) {
            System.err.println("⚠️ Automated Dummy Data Injection Failed: " + e.getMessage());
        }
    }
}
