package com.chefsystem.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseFixer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void fixNotificationSchema() {
        try {
            // 1. Allow NULL for chef_account_id
            jdbcTemplate.execute("ALTER TABLE system_notifications MODIFY chef_account_id BIGINT NULL");

            // 2. Ensure customer_id exists (it should have been added by Hibernate, but
            // let's be safe)
            try {
                jdbcTemplate.execute("ALTER TABLE system_notifications ADD COLUMN customer_id BIGINT NULL");
            } catch (Exception e) {
                // Column already exists
            }
        } catch (Exception e) {
            // Log error if needed
        }
    }
}
