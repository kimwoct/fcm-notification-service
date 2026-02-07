-- FCM Service Database Initialization
-- Run this script to create the fcm_service database and schema

-- Create database (run as superuser)
-- CREATE DATABASE fcm_service;

-- Connect to fcm_service database
\c fcm_service;

-- Create schema
CREATE SCHEMA IF NOT EXISTS fcm;

-- Set search path
SET search_path TO fcm, public;

-- FCM Token table
CREATE TABLE IF NOT EXISTS fcm_token (
    id SERIAL PRIMARY KEY,
    username VARCHAR(255) NOT NULL,
    fcm_token VARCHAR(500) NOT NULL,
    topics TEXT,
    device_info VARCHAR(255),
    is_active BOOLEAN DEFAULT true,
    create_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    update_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_used_date TIMESTAMP WITH TIME ZONE
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_fcm_token_username ON fcm_token(username);
CREATE INDEX IF NOT EXISTS idx_fcm_token_fcm_token ON fcm_token(fcm_token);
CREATE INDEX IF NOT EXISTS idx_fcm_token_is_active ON fcm_token(is_active);
CREATE INDEX IF NOT EXISTS idx_fcm_token_create_date ON fcm_token(create_date);

-- Composite indexes for common queries
CREATE INDEX IF NOT EXISTS idx_fcm_token_username_active ON fcm_token(username, is_active);

-- Comments for documentation
COMMENT ON TABLE fcm_token IS 'Stores Firebase Cloud Messaging tokens for push notifications';
COMMENT ON COLUMN fcm_token.username IS 'Username associated with the token';
COMMENT ON COLUMN fcm_token.fcm_token IS 'Firebase registration token';
COMMENT ON COLUMN fcm_token.topics IS 'JSON array of subscribed topics';
COMMENT ON COLUMN fcm_token.device_info IS 'Device/browser identifier';
COMMENT ON COLUMN fcm_token.is_active IS 'Whether the token is active';
COMMENT ON COLUMN fcm_token.create_date IS 'Token creation timestamp';
COMMENT ON COLUMN fcm_token.update_date IS 'Last update timestamp';
COMMENT ON COLUMN fcm_token.last_used_date IS 'Last successful usage timestamp';

-- Migration: Import data from old database (optional)
-- Uncomment and modify the following if migrating from existing database:
/*
INSERT INTO fcm_token (username, fcm_token, topics, device_info, is_active, create_date, update_date, last_used_date)
SELECT username, fcm_token, topics, device_info, is_active, create_date, update_date, last_used_date
FROM dblink('dbname=main_db user=postgres password=secret', 
            'SELECT username, fcm_token, topics, device_info, is_active, create_date, update_date, last_used_date FROM fcm_token')
AS t(username VARCHAR(255), fcm_token VARCHAR(500), topics TEXT, device_info VARCHAR(255), 
     is_active BOOLEAN, create_date TIMESTAMP WITH TIME ZONE, update_date TIMESTAMP WITH TIME ZONE, last_used_date TIMESTAMP WITH TIME ZONE);
*/
