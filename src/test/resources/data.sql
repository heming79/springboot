INSERT INTO users (username, password, email, status) VALUES 
('testuser', 'testpass123', 'test@example.com', 1),
('inactiveuser', 'inactivepass', 'inactive@example.com', 0);

INSERT INTO video_api_models (model_name, model_code, description, api_url, status, config) VALUES 
('Test Model 1', 'test-model-1', 'Test description 1', 'https://test1.example.com/api', 1, '{"param1": "value1"}'),
('Test Model 2', 'test-model-2', 'Test description 2', 'https://test2.example.com/api', 0, '{"param2": "value2"}');
