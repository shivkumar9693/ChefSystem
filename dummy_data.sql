
-- 1. CLEAR EXISTING DATA (Optional, but helps with clean seeding)
-- DELETE FROM reviews;
-- DELETE FROM bookings;
-- DELETE FROM chefs;
-- DELETE FROM chef_accounts;
-- DELETE FROM users;

-- 2. INSERT USERS (Admin, Chef, Customer)
-- Admin is usually seeded via DataSeeder.java, but let's ensure we have others.

-- John Doe (Chef)
INSERT INTO users (id, email, password, full_name, role, enabled, status, verification_status, created_at, updated_at)
VALUES (101, 'chef@test.com', '$2a$10$76Ym2q.Ie5o3o/3V7L.RSu4XQG8y1fG1Z5vG1Y.V8G1vG1Y.V8G1i', 'John Doe', 'CHEF', 1, 'ACTIVE', 'VERIFIED', NOW(), NOW());

-- Alice Smith (Customer)
INSERT INTO users (id, email, password, full_name, role, enabled, status, verification_status, created_at, updated_at)
VALUES (201, 'alice@test.com', '$2a$10$76Ym2q.Ie5o3o/3V7L.RSu4XQG8y1fG1Z5vG1Y.V8G1vG1Y.V8G1i', 'Alice Smith', 'CUSTOMER', 1, 'ACTIVE', 'VERIFIED', NOW(), NOW());

-- Jane Smith (Pending Chef)
INSERT INTO users (id, email, password, full_name, role, enabled, status, verification_status, created_at, updated_at)
VALUES (102, 'jane@test.com', '$2a$10$76Ym2q.Ie5o3o/3V7L.RSu4XQG8y1fG1Z5vG1Y.V8G1vG1Y.V8G1i', 'Jane Smith', 'CHEF', 1, 'ACTIVE', 'VERIFIED', NOW(), NOW());

-- 3. INSERT CHEF ACCOUNTS (Public/Chef portal identity)
INSERT INTO chef_accounts (id, full_name, email, phone, password_hash, account_status, availability_status, created_at, updated_at)
VALUES (1, 'John Doe', 'chef@test.com', '1234567890', '$2a$10$76Ym2q.Ie5o3o/3V7L.RSu4XQG8y1fG1Z5vG1Y.V8G1vG1Y.V8G1i', 'PROFILE_COMPLETED', 'ONLINE', NOW(), NOW());

INSERT INTO chef_accounts (id, full_name, email, phone, password_hash, account_status, availability_status, created_at, updated_at)
VALUES (2, 'Jane Smith', 'jane@test.com', '0987654321', '$2a$10$76Ym2q.Ie5o3o/3V7L.RSu4XQG8y1fG1Z5vG1Y.V8G1vG1Y.V8G1i', 'VERIFIED', 'OFFLINE', NOW(), NOW());

-- 4. INSERT ADMIN-SIDE CHEF PROFILES (linked to Users)
INSERT INTO chefs (
    id, user_id, specialty, location, latitude, longitude, 
    rating, total_earnings, total_bookings, status, 
    experience_years, bio, online, 
    complaints_count, acceptance_rate, cancellation_rate,
    created_at, updated_at
) VALUES (
    1, 101, 'Italian Cuisine', 'Mumbai, India', 19.0760, 72.8777,
    4.5, 7500.00, 3, 'APPROVED',
    10, 'Expert in authentic Italian dishes and pasta.', 1,
    0, 100.0, 0.0,
    NOW(), NOW()
);

INSERT INTO chefs (
    id, user_id, specialty, location, latitude, longitude, 
    rating, total_earnings, total_bookings, status, 
    experience_years, bio, online, 
    complaints_count, acceptance_rate, cancellation_rate,
    created_at, updated_at
) VALUES (
    2, 102, 'French Pastry', 'Delhi, India', 28.6139, 77.2090,
    0.0, 0.00, 0, 'PENDING',
    5, 'Specializing in croissants and macaroons.', 0,
    0, 100.0, 0.0,
    NOW(), NOW()
);

-- 5. INSERT BOOKINGS
INSERT INTO bookings (
    id, amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, created_at, updated_at
) VALUES (
    1, 2500.00, 250.00, DATE_SUB(NOW(), INTERVAL 2 DAY), 'COMPLETED', 'Italian', 201, 1, NOW(), NOW()
);

INSERT INTO bookings (
    id, amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, created_at, updated_at
) VALUES (
    2, 5000.00, 500.00, DATE_SUB(NOW(), INTERVAL 5 DAY), 'COMPLETED', 'Fine Dining', 201, 1, NOW(), NOW()
);

INSERT INTO bookings (
    id, amount, admin_commission, scheduled_date, status, cuisine_type, user_id, chef_account_id, created_at, updated_at
) VALUES (
    3, 3000.00, 300.00, DATE_ADD(NOW(), INTERVAL 3 DAY), 'CONFIRMED', 'Indian', 201, 1, NOW(), NOW()
);

-- 6. INSERT REVIEWS (Linked to completions)
INSERT INTO reviews (
    id, user_id, chef_id, chef_account_id, booking_id, rating, comment, hidden, flagged, created_at, updated_at
) VALUES (
    1, 201, 1, 1, 1, 5, 'Absolutely amazing food! The pasta was fresh and authentic.', 0, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW()
);

INSERT INTO reviews (
    id, user_id, chef_id, chef_account_id, booking_id, rating, comment, hidden, flagged, created_at, updated_at
) VALUES (
    2, 201, 1, 1, 2, 4, 'Great experience, though the dessert was a bit too sweet.', 0, 0, DATE_SUB(NOW(), INTERVAL 4 DAY), NOW()
);
