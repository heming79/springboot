# Spring Boot Demo 项目

一个基于 Spring Boot 的 RESTful API 项目，集成了 MyBatis、MySQL 和 Redis，包含用户管理和视频API模型管理功能。

## 技术栈

- **Java 11**
- **Spring Boot 2.7.18**
- **MyBatis 2.3.1** (ORM框架)
- **MySQL 8.0.35** (使用Docker镜像)
- **Redis 7** (缓存)
- **JUnit 5** (单元测试)
- **Mockito** (Mock测试)
- **Testcontainers** (集成测试)

## 项目结构

```
springboot/
├── docker/
│   └── mysql/
│       └── init.sql                    # MySQL初始化脚本
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties    # Maven Wrapper配置
├── src/
│   ├── main/
│   │   ├── java/com/example/
│   │   │   ├── config/
│   │   │   │   └── RedisConfig.java    # Redis配置
│   │   │   ├── controller/
│   │   │   │   ├── UserController.java
│   │   │   │   └── VideoApiModelController.java
│   │   │   ├── dto/
│   │   │   │   ├── UserDTO.java
│   │   │   │   ├── UserResponseDTO.java
│   │   │   │   ├── VideoApiModelDTO.java
│   │   │   │   └── VideoApiModelResponseDTO.java
│   │   │   ├── entity/
│   │   │   │   ├── User.java
│   │   │   │   └── VideoApiModel.java
│   │   │   ├── exception/
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   └── DuplicateResourceException.java
│   │   │   ├── mapper/
│   │   │   │   ├── UserMapper.java
│   │   │   │   └── VideoApiModelMapper.java
│   │   │   ├── service/
│   │   │   │   ├── UserService.java
│   │   │   │   └── VideoApiModelService.java
│   │   │   └── SpringbootDemoApplication.java
│   │   └── resources/
│   │       ├── mapper/
│   │       │   ├── UserMapper.xml
│   │       │   └── VideoApiModelMapper.xml
│   │       └── application.yml
│   └── test/
│       ├── java/com/example/
│       │   ├── config/
│       │   │   └── TestRedisConfig.java
│       │   ├── controller/
│       │   │   ├── UserControllerIntegrationTest.java
│       │   │   └── VideoApiModelControllerIntegrationTest.java
│       │   └── service/
│       │       ├── UserServiceTest.java
│       │       └── VideoApiModelServiceTest.java
│       └── resources/
│           ├── application-test.yml
│           ├── schema.sql
│           └── data.sql
├── docker-compose.yml                    # Docker编排配置
├── mvnw.cmd                              # Maven Wrapper (Windows)
├── pom.xml                               # Maven依赖配置
└── README.md
```

## 默认用户名和密码

项目初始化时会自动创建以下默认用户（在 `docker/mysql/init.sql` 中定义）：

| 用户名 | 密码 | 邮箱 | 状态 |
|--------|------|------|------|
| admin | **admin123** | admin@example.com | 活跃 (1) |
| user1 | **user123** | user1@example.com | 活跃 (1) |

> **注意**: 
> - 此处密码使用明文存储仅用于演示目的
> - 实际生产环境请务必使用 BCrypt 等加密算法加密密码

初始化时还会创建以下默认视频API模型：

| 模型名称 | 模型代码 | 状态 |
|----------|----------|------|
| OpenAI GPT-4V | openai-gpt4v | 活跃 (1) |
| Google Gemini Pro Vision | gemini-pro-vision | 活跃 (1) |
| AWS Rekognition | aws-rekognition | 活跃 (1) |

## API 接口

### 用户管理接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | `/api/users` | 获取所有用户 |
| GET | `/api/users/{id}` | 根据ID获取用户 |
| GET | `/api/users/username/{username}` | 根据用户名获取用户 |
| POST | `/api/users` | 创建用户 |
| PUT | `/api/users/{id}` | 更新用户 |
| DELETE | `/api/users/{id}` | 删除用户 |
| GET | `/api/users/status/{status}` | 根据状态获取用户列表 |

### 视频API模型管理接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | `/api/video-models` | 获取所有模型 |
| GET | `/api/video-models/{id}` | 根据ID获取模型 |
| GET | `/api/video-models/code/{modelCode}` | 根据代码获取模型 |
| POST | `/api/video-models` | 创建模型 |
| PUT | `/api/video-models/{id}` | 更新模型 |
| DELETE | `/api/video-models/{id}` | 删除模型 |
| GET | `/api/video-models/status/{status}` | 根据状态获取模型列表 |

## 快速开始

### 环境要求

- Java 11+
- Docker (用于运行MySQL和Redis容器，以及集成测试)
- Docker已下载的镜像：`mysql:8.0.35`

### 方式1：使用 Docker Compose（推荐）

1. **启动 MySQL 和 Redis 容器**：
```bash
docker-compose up -d
```

2. **运行应用**：
```bash
# 使用 Maven Wrapper（Windows）
.\mvnw.cmd spring-boot:run

# 或使用全局 Maven（如果已安装）
mvn spring-boot:run
```

3. **访问应用**：
- 应用地址：http://localhost:8080

### 方式2：手动启动

1. **启动 MySQL 8.0.35 容器**：
```bash
docker run -d --name mysql8 `
  -e MYSQL_ROOT_PASSWORD=root123 `
  -e MYSQL_DATABASE=springboot_demo `
  -e MYSQL_USER=demo `
  -e MYSQL_PASSWORD=demo123 `
  -p 3306:3306 `
  mysql:8.0.35
```

2. **启动 Redis 容器**：
```bash
docker run -d --name redis7 -p 6379:6379 redis:7-alpine
```

3. **运行应用**：
```bash
.\mvnw.cmd spring-boot:run
```

## 数据库配置

### MySQL 配置

- **主机**：localhost
- **端口**：3306
- **数据库**：springboot_demo
- **用户名**：demo
- **密码**：demo123

### Redis 配置

- **主机**：localhost
- **端口**：6379
- **数据库**：0
- **密码**：无

## 运行测试

### 运行单元测试

```bash
# 运行所有单元测试
.\mvnw.cmd test -Dtest="*ServiceTest"

# 运行 UserService 测试
.\mvnw.cmd test -Dtest="UserServiceTest"

# 运行 VideoApiModelService 测试
.\mvnw.cmd test -Dtest="VideoApiModelServiceTest"
```

### 运行集成测试

> **注意**: 集成测试需要 Docker 环境，Testcontainers 会自动启动临时的 MySQL 和 Redis 容器。

```bash
# 运行所有集成测试
.\mvnw.cmd test -Dtest="*IntegrationTest"

# 运行用户管理集成测试
.\mvnw.cmd test -Dtest="UserControllerIntegrationTest"

# 运行视频模型集成测试
.\mvnw.cmd test -Dtest="VideoApiModelControllerIntegrationTest"
```

### 运行所有测试

```bash
.\mvnw.cmd test
```

### 编译项目

```bash
# 编译并跳过测试
.\mvnw.cmd clean package -DskipTests

# 编译并运行所有测试
.\mvnw.cmd clean package
```

## 缓存功能

项目集成了 Redis 缓存，用于提高数据访问性能：

### 缓存策略

- **用户数据缓存**：
  - 缓存键：`user:{id}`
  - 过期时间：30分钟
  - 更新/删除时自动清除缓存

- **视频模型数据缓存**：
  - 缓存键：`video_model:{id}` 和 `video_model:code:{modelCode}`
  - 过期时间：30分钟
  - 更新/删除时自动清除缓存

## 异常处理

项目实现了统一的异常处理：

| 异常类型 | HTTP状态码 | 描述 |
|----------|------------|------|
| ResourceNotFoundException | 404 Not Found | 资源不存在 |
| DuplicateResourceException | 409 Conflict | 资源重复（如用户名、模型代码已存在） |
| MethodArgumentNotValidException | 400 Bad Request | 参数验证失败 |
| 其他异常 | 500 Internal Server Error | 服务器内部错误 |

## 参数验证

使用 JSR-380 进行参数验证：

### UserDTO 验证规则

| 字段 | 规则 |
|------|------|
| username | 非空，长度3-50 |
| password | 非空，长度6-100 |
| email | 邮箱格式 |

### VideoApiModelDTO 验证规则

| 字段 | 规则 |
|------|------|
| modelName | 非空，最大长度100 |
| modelCode | 非空，最大长度50 |
| apiUrl | 非空，最大长度500 |

## 构建和部署

### 构建可执行 JAR

```bash
.\mvnw.cmd clean package -DskipTests
```

生成的 JAR 文件位于：`target/springboot-demo-1.0.0.jar`

### 运行 JAR

```bash
java -jar target/springboot-demo-1.0.0.jar
```

### Docker 部署

项目已包含 `docker-compose.yml`，可以直接使用：

```bash
# 启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

## 开发说明

### 项目配置文件

- `src/main/resources/application.yml`：主配置文件
- `src/test/resources/application-test.yml`：测试环境配置

### 添加新的 MyBatis Mapper

1. 在 `com.example.mapper` 包下创建 Mapper 接口
2. 在 `src/main/resources/mapper/` 下创建对应的 XML 文件
3. 确保 `@MapperScan` 注解已包含正确的包路径

### 添加新的 Controller

1. 在 `com.example.controller` 包下创建 Controller 类
2. 使用 `@RestController` 和 `@RequestMapping` 注解
3. 注入对应的 Service

### 添加测试

- **单元测试**：在 `src/test/java` 下创建，使用 `@ExtendWith(MockitoExtension.class)`
- **集成测试**：使用 Testcontainers，添加 `@Testcontainers` 和 `@Container` 注解

## 许可证

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！
