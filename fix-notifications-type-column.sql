-- Fix notifications table to support all notification types
-- Run this SQL script in your MySQL database

USE chefsystem; -- Change this to your database name if different

-- Check current column definition
SHOW COLUMNS FROM notifications LIKE 'type';

-- Fix the type column to support longer enum values
ALTER TABLE notifications MODIFY COLUMN type VARCHAR(50) NOT NULL;

-- Verify the change
SHOW COLUMNS FROM notifications LIKE 'type';

-- Test query to ensure it works
SELECT COUNT(*) as total_notifications FROM notifications;

COMMIT;
