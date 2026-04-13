# 企业微信会话内容存档系统

企业微信会话内容存档的后台同步服务，自动从企业微信拉取聊天记录并存储到 PostgreSQL 数据库，媒体文件上传至 S3/MinIO 对象存储。

## 功能特性

- 🔄 **自动同步**: 定时从企业微信拉取聊天消息（每5分钟）
- 💾 **数据存储**: PostgreSQL 存储消息元数据和内容
- 🗂️ **媒体文件**: 自动下载并上传至 S3/MinIO
- 🔐 **RSA 解密**: 支持 PKCS#1/PKCS#8 格式私钥解密消息
- 🐳 **容器化部署**: Docker Compose 一键部署
- 📊 **健康检查**: 内置 Spring Boot Actuator 监控端点

## 快速开始

### 前置条件

- Linux 服务器 (x86-64)
- Docker & Docker Compose 20.10+
- 企业微信「会话内容存档」API 权限已开通
- RSA 密钥对已生成

### 1. 上传公钥到企业微信

1. 登录 [企业微信管理后台](https://work.weixin.qq.com/wework_admin)
2. 进入「管理工具」→「会话内容存档」
3. 上传 `public_key.pem` 公钥内容

### 2. 配置环境变量

```bash
cp .env.example .env
vim .env
```

修改以下 5 项：

```env
WECOM_CORP_ID=your_corp_id
WECOM_SECRET=your_secret
DB_PASSWORD=your_db_password
S3_ACCESS_KEY=minioadmin
S3_SECRET_KEY=minioadmin
```

### 3. 启动服务

```bash
docker compose up -d --build
```

### 4. 验证

```bash
# 检查健康状态
curl http://localhost:8080/actuator/health

# 查看日志
docker compose logs -f app
```

## 项目结构

```
wework-msg-archive/
├── docker-compose.yml          # Docker 编排配置
├── Dockerfile                  # 应用镜像构建
├── .env.example                # 环境变量模板
├── pom.xml                     # Maven 配置
├── libWeWorkFinanceSdk_Java.so # JNI 原生库 (x86-64)
├── private_key.pem             # RSA 私钥（自行生成，勿提交Git）
├── public_key.pem              # RSA 公钥（上传到企业微信）
├── DEPLOY.md                   # 详细部署文档
└── src/
    └── main/
        ├── java/org/dromara/wework/     # Java 源码
        │   ├── WeComArchiveApplication.java
        │   ├── config/                  # 配置类
        │   ├── crypto/                  # RSA 解密
        │   ├── entity/                  # JPA 实体
        │   ├── model/                   # 消息模型
        │   ├── repository/              # 数据访问
        │   ├── sdk/                     # JNI SDK 封装
        │   ├── scheduler/               # 定时任务
        │   └── service/                 # 业务逻辑
        └── resources/
            ├── application.yml          # 主配置
            ├── application-docker.yml   # Docker 环境配置
            └── db/migration/            # Flyway 数据库迁移
```

## 数据库表结构

| 表名 | 说明 |
|------|------|
| `wecom_message` | 聊天消息主表（含 JSONB 消息内容） |
| `sync_checkpoint` | 同步检查点（记录上次同步位置） |
| `media_file` | 媒体文件下载状态追踪 |
| `shedlock` | 分布式锁（防止重复同步） |

## 配置说明

### 环境变量（.env）

| 变量 | 必填 | 说明 |
|------|------|------|
| `WECOM_CORP_ID` | ✅ | 企业微信 CorpID |
| `WECOM_SECRET` | ✅ | 会话存档应用 Secret |
| `WECOM_RSA_KEY_PATH` | ⚠️ | 私钥路径（保持默认 `/certs/wecom_private_key.pem`） |
| `DB_PASSWORD` | ✅ | PostgreSQL 密码 |
| `S3_ACCESS_KEY` | ✅ | MinIO 访问密钥 |
| `S3_SECRET_KEY` | ✅ | MinIO 密钥 |

### 消息类型支持

支持 32 种企业微信消息类型：文本、图片、语音、视频、文件、链接、小程序、图文、位置、名片、红包、撤回、语音通话、视频通话、会议邀请、在线文档等。

## 常用命令

```bash
# 查看实时日志
docker compose logs -f app

# 重启应用
docker compose restart app

# 进入数据库
docker compose exec postgres psql -U postgres -d wework

# 停止服务
docker compose down

# 完全重置（删除数据卷）
docker compose down -v
```

## 技术栈

- **Java 17** + Spring Boot 3.4
- **PostgreSQL 16** + JSONB 存储
- **MinIO** S3 兼容对象存储
- **Flyway** 数据库迁移
- **ShedLock** 分布式锁
- **Resilience4j** 熔断限流

## 许可证

MIT License