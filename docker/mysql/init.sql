CREATE DATABASE IF NOT EXISTS springboot_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE springboot_demo;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    status TINYINT DEFAULT 1 COMMENT '1: active, 0: inactive',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS video_api_models (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    model_name VARCHAR(100) NOT NULL,
    model_code VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    api_url VARCHAR(500) NOT NULL,
    api_key VARCHAR(255),
    status TINYINT DEFAULT 1 COMMENT '1: active, 0: inactive',
    config JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_model_code (model_code),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 默认用户数据
-- 密码说明：此处存储的是明文密码（演示用），实际生产环境应使用BCrypt等加密算法
-- 默认账号信息：
--   用户名: admin  密码: admin123
--   用户名: user1  密码: user123
INSERT INTO users (username, password, email, status) VALUES 
('admin', 'admin123', 'admin@example.com', 1),
('user1', 'user123', 'user1@example.com', 1);

INSERT INTO video_api_models (model_name, model_code, description, api_url, status, config) VALUES 
('OpenAI GPT-4V', 'openai-gpt4v', 'OpenAI GPT-4 Vision API for video analysis', 'https://api.openai.com/v1/chat/completions', 1, '{"max_tokens": 4096, "temperature": 0.7}'),
('Google Gemini Pro Vision', 'gemini-pro-vision', 'Google Gemini Pro Vision API', 'https://generativelanguage.googleapis.com/v1beta/models/gemini-pro-vision:generateContent', 1, '{"maxOutputTokens": 2048}'),
('AWS Rekognition', 'aws-rekognition', 'AWS Rekognition video analysis service', 'https://rekognition.{region}.amazonaws.com', 1, '{"region": "us-east-1"}');
