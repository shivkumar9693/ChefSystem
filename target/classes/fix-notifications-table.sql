-- Fix for existing notifications table
-- Run this if you're getting "Data truncated for column 'type'" error

ALTER TABLE notifications MODIFY COLUMN type VARCHAR(50) NOT NULL;
