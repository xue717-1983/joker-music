# Joker Music Server

Joker Music Server 是音乐平台的后端 REST API 服务，为用户端和管理端提供认证授权、内容管理、用户互动、缓存和媒体文件管理能力。

## 技术栈

- Java 17
- Spring Boot 3.3
- Spring MVC
- MyBatis-Plus 3.5
- MySQL 8
- Redis
- MinIO
- JWT
- Druid
- Jakarta Validation
- Maven

## 分层结构

```text
cn.edu.seig.jokermusic
├─ config/         MyBatis、Redis、MinIO、CORS 和权限配置
├─ controller/     REST 接口
├─ interceptor/    JWT 登录与角色权限拦截
├─ service/        业务接口与实现
├─ mapper/         MyBatis-Plus Mapper
├─ model/
│  ├─ dto/         请求参数对象
│  ├─ entity/      数据库实体
│  └─ vo/          返回视图对象
├─ result/         统一响应与分页结果
├─ handler/        全局异常处理
├─ enumeration/    业务枚举
└─ util/           JWT、ThreadLocal、验证码和类型转换工具
```

一次典型请求的处理链路：

```text
HTTP 请求
  -> LoginInterceptor
  -> Controller
  -> Service
  -> Mapper
  -> MySQL / Redis / MinIO
  -> Result 统一响应
```

## 核心能力

### 用户与管理员认证

- 用户注册、登录和退出
- 管理员登录和退出
- JWT 携带用户 ID、管理员 ID、用户名和角色
- Token 同步写入 Redis，并设置有效期
- 请求拦截器同时校验 JWT、Redis Token 和角色路径权限
- 请求身份通过 ThreadLocal 传递，并在请求结束后清理

### 音乐内容

- 歌手、歌曲、歌单和轮播图 CRUD
- 分页与条件查询
- 歌单和歌曲多对多关系维护
- 歌曲与风格多对多关系维护
- 推荐歌曲、推荐歌单和随机内容查询

推荐采用基于收藏曲风的规则：统计收藏歌曲/歌单的曲风频率，优先查询相近风格内容，排除已收藏项；候选不足时随机补足。当前不读取播放历史，不使用机器学习模型。

### 用户互动

- 收藏与取消收藏歌曲
- 收藏与取消收藏歌单
- 歌曲和歌单评论
- 评论点赞关联到具体用户，数据库复合主键保证同一用户对同一评论只计一次
- 用户反馈提交、个人历史查询及后台状态处理与回复

### Redis

- 登录 Token
- 邮箱验证码
- 用户、歌曲、歌手、歌单、收藏和轮播图缓存
- 数据变更后通过 `@CacheEvict` 清理相关缓存

### MinIO

- 用户头像：`users/`
- 歌手头像：`artists/`
- 歌曲封面：`songCovers/`
- 歌曲音频：`songs/`
- 歌单封面：`playlists/`
- 轮播图：`banners/`

MySQL 只保存媒体 URL。替换图片时会删除旧 MinIO 对象；删除用户、歌手、歌曲、歌单或轮播图时会清理相关媒体文件。

歌曲下载由登录用户通过 `/song/download/{id}` 获取 5 分钟有效的 MinIO 预签名 URL。后端验证音源对象存在后，签名 URL 设置附件响应头和安全文件名，浏览器直接从 MinIO 流式下载，避免将整个音频文件缓存在前端内存中。

管理员通过 `PATCH /admin/updateSongAudio/{id}` 上传 MP3 音源和时长。后端校验文件、时长及歌曲记录后先上传新对象并更新 `audio_url`、`duration`，更新成功后再清理旧音源；二进制文件保存在 MinIO，不写入 MySQL。

歌词接口 `GET /song/getLyrics/{id}` 优先读取 `tb_song.lyric`。字段为空时，服务端按歌曲名、歌手及音频时长请求 LRCLIB，并限制时长偏差后才采用匹配结果；成功结果缓存回 `tb_song.lyric`。网络错误、超时或 LRCLIB 5xx 时自动重试一次；确认未匹配或纯音乐时返回对应结果，不将其混同为服务故障。

## 数据库

初始化脚本：

```text
sql/joker_music.sql
```

默认数据库名为了兼容现有数据仍为：

```text
vibe_music
```

SQL 文件名不会决定数据库名称，实际连接信息以 `src/main/resources/application.yml` 为准。

主要数据表：

| 表 | 说明 |
| --- | --- |
| `tb_admin` | 管理员 |
| `tb_user` | 用户 |
| `tb_artist` | 歌手 |
| `tb_song` | 歌曲 |
| `tb_playlist` | 歌单 |
| `tb_playlist_binding` | 歌单歌曲关联 |
| `tb_style` | 音乐风格 |
| `tb_genre` | 歌曲风格关联 |
| `tb_comment` | 评论 |
| `tb_comment_like` | 评论与点赞用户的关联 |
| `tb_user_favorite` | 用户收藏 |
| `tb_banner` | 轮播图 |
| `tb_feedback` | 用户反馈、状态、管理员回复和最近处理信息 |

## 图片和音频字段

| 数据表 | 字段 | 内容 |
| --- | --- | --- |
| `tb_user` | `user_avatar` | 用户头像 URL |
| `tb_artist` | `avatar` | 歌手头像 URL |
| `tb_song` | `cover_url` | 歌曲封面 URL |
| `tb_song` | `audio_url` | 音频 URL |
| `tb_playlist` | `cover_url` | 歌单封面 URL |
| `tb_banner` | `banner_url` | 轮播图 URL |

仓库中的 SQL 文件是静态初始化快照，应用运行后新增的数据不会自动写回 SQL 文件。迁移或备份时应重新导出运行中的 MySQL 数据库。

已有数据库升级评论点赞功能时，执行 `sql/migration_comment_like.sql`；全新初始化时使用 `sql/joker_music.sql`。原有 `tb_comment.like_count` 会保留为历史计数基线，新增点赞从此之后按用户关系精确记录，旧计数无法追溯到具体点赞用户。

已有数据库升级反馈处理功能时，执行一次 `sql/migration_feedback_processing.sql`。该迁移为既有反馈添加“待处理”默认状态；全新数据库直接使用已包含这些字段的 `sql/joker_music.sql`。

歌曲时长核验发现异常时，执行 `sql/migration_song_duration_correction.sql` 修正 7 首歌曲的时长；新建数据库使用的 `sql/joker_music.sql` 也已包含相同修正。数值单位为秒，来源为对应 MP3/FLAC 音频流元数据。

## 本地环境准备

### MySQL

```sql
CREATE DATABASE vibe_music
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

随后导入：

```text
sql/joker_music.sql
```

### Redis

本地默认端口为 `6379`。Redis 用于会话、验证码和缓存，不替代 MySQL 持久化。

### MinIO

本地默认端口：

```text
API:     9000
Console: 9001
```

默认 Bucket 名称为 `vibe-music-data`，实际部署可通过 `MINIO_BUCKET` 覆盖。Bucket 需要允许后端读写；浏览器直接读取媒体 URL 时还需要设置下载权限。

## 配置

配置文件：

```text
src/main/resources/application.yml
```

需要配置：

- MySQL URL、用户名和密码
- Redis 地址、端口和密码
- MinIO endpoint、access key、secret key 和 bucket
- 邮件 SMTP 环境变量：`MAIL_HOST`、`MAIL_PORT`、`MAIL_USERNAME`、`MAIL_PASSWORD`

不要把真实生产密码提交到仓库。仓库只提供 `.env.example` 模板；本地可复制为未跟踪的 `.env` 并填写配置，Spring Boot 会自动读取该文件。生产环境优先使用服务器环境变量或密钥管理服务。

管理员注册接口默认关闭。首次初始化时，可暂时将 `.env` 中的 `ADMIN_REGISTRATION_ENABLED` 设为 `true`，注册首个管理员后立即恢复为 `false` 并重启服务；不要在公网长期开放管理员注册。

邮箱注册和密码重置依赖可用的 SMTP 服务。`MAIL_USERNAME` 填发件邮箱，`MAIL_PASSWORD` 填邮箱服务商生成的 SMTP 授权码，不要使用邮箱网页登录密码。默认使用 465 隐式 SSL；使用 587 STARTTLS 时需将 `MAIL_PORT` 设为 `587`、`MAIL_SMTP_SSL` 设为 `false`，并将 `MAIL_SMTP_STARTTLS` 和 `MAIL_SMTP_STARTTLS_REQUIRED` 设为 `true`。PowerShell 启动示例：

```powershell
$env:MAIL_HOST = "你的 SMTP 主机"
$env:MAIL_PORT = "465"
$env:MAIL_USERNAME = "你的发件邮箱"
$env:MAIL_PASSWORD = "邮箱 SMTP 授权码"
$env:MAIL_SMTP_SSL = "true"
$env:MAIL_SMTP_STARTTLS = "false"
$env:JWT_SECRET = "至少32字符的随机密钥，请使用本地秘密值"
.\mvnw.cmd spring-boot:run
```

## 启动与构建

Windows：

```powershell
.\mvnw.cmd spring-boot:run
```

构建可执行 JAR：

```powershell
.\mvnw.cmd -DskipTests package
```

生成文件：

```text
target/joker-music-server-0.0.1-SNAPSHOT.jar
```

运行：

```powershell
java -jar target/joker-music-server-0.0.1-SNAPSHOT.jar
```

服务默认监听 `8080`。

管理首页趋势接口为 `GET /admin/dashboard/trends?days=365`，支持 30、90、365 天。接口根据数据库中的用户注册和反馈提交时间聚合数据，并为无记录的日期或月份补零。歌曲和歌单当前没有创建时间字段，因此不输出虚构的内容新增趋势。

## 主要接口分组

| 前缀 | 功能 |
| --- | --- |
| `/user` | 用户注册、登录和个人资料 |
| `/admin` | 管理员与后台管理接口 |
| `/artist` | 用户端歌手查询 |
| `/song` | 用户端歌曲查询 |
| `/playlist` | 用户端歌单查询 |
| `/favorite` | 收藏管理 |
| `/comment` | 评论管理 |
| `/feedback` | 提交反馈、查询当前用户的反馈及处理结果 |
| `/banner` | 用户端轮播图 |
| `/admin` | 后台反馈检索、状态更新和回复 |

项目当前未集成 Swagger，接口定义以 Controller 源码为准。

## 数据持久化

- 正常关闭 Java 服务不会删除 MySQL 数据和 MinIO 文件。
- 正常关闭 Docker Desktop 不会删除已挂载的 MinIO 目录和 Redis volume。
- 换设备时必须同时迁移 MySQL 和 MinIO，仅复制 JAR 或源代码无法恢复图片与音频。
- 当前媒体 URL 中存在 `localhost` 或 `127.0.0.1`，跨设备部署时必须替换成服务器 IP 或域名。

## 构建与验证状态

- Maven 生产打包已通过。
- 用户、歌手、歌曲、歌单和轮播图的新增上传链路已通过接口验证。
- 用户头像替换与删除后的 MinIO 清理已通过端到端验证。
- 管理列表升序查询和业务时间迁移已通过真实数据库验证。
- 自动化单元测试和集成测试覆盖仍有限，需要继续补充。

## 安全与改进项

- 当前密码摘要使用 MD5，应升级为 BCrypt 或 Argon2。
- JWT 密钥和外部服务凭据应改为环境变量或密钥管理服务。
- 文件上传应进一步增加 MIME 校验、扩展名白名单和文件内容检测。
- 多步骤数据库写入需要补充明确的事务边界。
- 缓存 TTL 配置需要统一，避免配置文件和 RedisCacheManager 不一致。
- 连续编号策略仅适用于当前单实例演示环境，生产系统应采用普通自增、雪花 ID 或 UUID。

## 开源说明

本模块在 MIT 许可的已有代码基础上进行了 Joker Music 业务改造、包名重构、上传链路完善、数据迁移和部署联调。许可证与原始版权声明见 [LICENSE](LICENSE)。

项目仅用于学习、作品集展示和技术交流，部署者应确保音乐、图片及用户数据的来源合法合规。
