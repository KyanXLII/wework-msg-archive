# 企业微信会话存档部署手册

本文档提供详细的部署步骤，适合首次部署或生产环境使用。快速参考请查看 [README.md](./README.md)。

## 前置条件

- Linux 服务器（x86-64 架构）
- Docker 20.10+ 和 Docker Compose 2.0+ 已安装
- 企业微信后台已开通「会话内容存档」API 权限
- RSA 密钥对已生成（`private_key.pem` 和 `public_key.pem`）

## 一、准备 RSA 密钥

### 1. 上传公钥到企业微信（只需一次）

1. 登录 [企业微信管理后台](https://work.weixin.qq.com/wework_admin)
2. 进入「管理工具」→「会话内容存档」
3. 点击「设置消息加密公钥」
4. 复制 `public_key.pem` 的全部内容，粘贴到输入框
5. 保存

### 2. 私钥放置位置

**宿主机（Linux）**: 项目根目录 `/opt/wework-msg-archive/private_key.pem`

**无需创建 `certs/` 目录**，docker-compose 会自动挂载到容器内。

## 二、上传项目到服务器

### 方式一：打包上传（推荐）

```bash
# 在项目根目录执行
tar czvf deploy.tar.gz \
  --exclude='target' --exclude='.git' --exclude='.idea' \
  --exclude='*.iml' --exclude='.DS_Store' .

# 上传到服务器
scp deploy.tar.gz root@your-server-ip:/opt/

# 解压
ssh root@your-server-ip "mkdir -p /opt/wework-msg-archive && tar xzvf /opt/deploy.tar.gz -C /opt/wework-msg-archive"
```

### 方式二：Git 克隆

```bash
ssh root@your-server-ip
cd /opt
git clone https://github.com/KyanXLII/wework-msg-archive.git
cd wework-msg-archive
```

## 三、配置环境变量

```bash
cd /opt/wework-msg-archive
cp .env.example .env
vim .env
```

**必须修改的 5 项**：

```env
WECOM_CORP_ID=wwxxxxxxxxxxxxxxxx          # 企业微信 CorpID
WECOM_SECRET=xxxxxxxxxxxxxxxxxxxxxxxx     # 会话存档 Secret
DB_PASSWORD=YourStrongPassword123!        # PostgreSQL 密码
S3_ACCESS_KEY=minioadmin                  # MinIO 访问密钥
S3_SECRET_KEY=minioadmin                  # MinIO 密钥
```

**重要**：`WECOM_RSA_KEY_PATH` 保持默认 `/certs/wecom_private_key.pem`，**不要修改**。

## 四、检查文件清单

```bash
cd /opt/wework-msg-archive

# 确认必需文件存在
ls -la .env docker-compose.yml Dockerfile private_key.pem libWeWorkFinanceSdk_Java.so

# 确认私钥权限（应为 600）
chmod 600 private_key.pem
ls -la private_key.pem
```

## 五、启动服务

```bash
cd /opt/wework-msg-archive

# 构建并启动
docker compose up -d --build

# 查看启动日志
docker compose logs -f app
```

## 六、验证部署

```bash
# 检查容器状态（3个容器都应显示 healthy）
docker compose ps

# 健康检查端点
curl http://localhost:8080/actuator/health
# 应返回: {"status":"UP"}

# 查看同步日志
docker compose logs app | grep -E "started|sync|消息"
```

## 七、数据管理

### 数据库查询

```bash
# 进入 PostgreSQL
docker compose exec postgres psql -U postgres -d wework

# 常用查询
SELECT COUNT(*) FROM wecom_message;                    # 消息总数
SELECT * FROM sync_checkpoint;                         # 同步进度
SELECT COUNT(*), sync_status FROM media_file GROUP BY sync_status;  # 媒体文件状态
```

### 数据备份

```bash
# 导出数据库
docker compose exec postgres pg_dump -U postgres wework > backup_$(date +%Y%m%d).sql

# 备份 MinIO 数据（volume 方式）
docker run --rm -v wework-msg-archive_minio_data:/data -v $(pwd):/backup alpine tar czvf /backup/minio_backup.tar.gz -C /data .
```

## 八、运维命令

```bash
# 重启应用
docker compose restart app

# 查看实时日志
docker compose logs -f app

# 停止所有服务（保留数据）
docker compose down

# 完全重置（⚠️ 删除所有数据卷）
docker compose down -v
```

## 九、常见问题

### Q: 日志显示 "Failed to read RSA key file"
**A:** 
- 确认 `private_key.pem` 在项目根目录
- 确认文件权限为 600 (`chmod 600 private_key.pem`)
- 确认 `.env` 中 `WECOM_RSA_KEY_PATH` 保持默认 `/certs/wecom_private_key.pem`

### Q: 数据库连接失败
**A:**
- 检查 PostgreSQL 容器是否健康：`docker compose ps postgres`
- 确认 `.env` 中 `DB_PASSWORD` 设置正确

### Q: 同步没有数据
**A:**
- 确认企业微信后台已开通「会话内容存档」权限
- 确认 `WECOM_CORP_ID` 和 `WECOM_SECRET` 正确
- 检查日志：`docker compose logs app | grep -i error`

### Q: 数据存储在哪里？
**A:** 数据通过 Docker volumes 持久化：
- PostgreSQL: `wework-msg-archive_postgres_data`
- MinIO: `wework-msg-archive_minio_data`

查看：`docker volume ls | grep wework`

## 十、安全建议

1. **立即修改默认密码**: `DB_PASSWORD`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`
2. **防火墙设置**: 限制 9001 (MinIO 控制台) 和 5432 (PostgreSQL) 端口的外部访问
3. **私钥保护**: 确保 `private_key.pem` 权限为 600，且不在 Git 中
4. **定期备份**: 设置定时任务备份数据库和 MinIO 数据
