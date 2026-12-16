# Joker Music 音乐平台

**个人全栈项目 · 音乐用户端、内容管理端与后端服务**

后续开发以 [V2 精简版开发方案](docs/v2/README.md) 为准。下文记录当前版本，会员交易、限量抢券和微服务拆分属于规划中的功能。

新环境可先按 [M01 构建与隔离回归说明](docs/v2/m01.md) 验证后端及两个前端，无需导入历史用户数据或下载音乐包。

Joker Music 是一个前后端分离的 Web 音乐平台。管理员可以维护曲库、上传音源和封面，用户可以搜索、播放和下载歌曲，收藏内容或参与评论。平台还支持用户提交反馈、管理员处理及回复，以及运营数据统计。

我在开源音乐项目与管理后台模板的基础上，独立负责 Joker Music 版本的功能扩展、前端改版、后端接口迭代和本地部署联调。我的主要工作集中在搜索与播放体验、媒体上传与替换、反馈处理与趋势看板，以及数据库和媒体数据的迁移配置。

**个人全栈项目 · 主要工作**

- 在开源音乐项目基础上独立负责 Joker Music 版本的全栈迭代与三端联调，使用 Vue 3、TypeScript 和 Spring Boot 完善歌曲、歌手和歌单的统一搜索、播放队列与同步歌词，处理队列项缺少音源地址及外部歌词服务临时失败的场景。
- 打通管理端表单、Spring 文件接口、MinIO 和 MySQL 的媒体管理流程，支持音源试听、时长读取、替换和旧对象清理，通过限时预签名 URL 实现登录后直接下载音频。
- 完善用户反馈、管理员回复和状态流转，按日或月聚合注册与反馈数据并接入 ECharts 看板。整理 SQL 初始化、迁移脚本和媒体恢复步骤，支持本地复现完整业务流程。

## 功能范围

| 模块 | 已实现功能 |
| --- | --- |
| 内容发现 | 首页轮播、歌曲和歌单推荐，曲库、歌手与歌单浏览，按歌曲、歌手和歌单分类搜索。 |
| 音乐播放 | 播放与暂停、切歌、进度跳转、音量调节、播放模式切换，支持队列追加、排序、移除及同步歌词。 |
| 账号与互动 | 邮箱验证码注册与找回密码、登录与退出、个人资料及头像维护、歌曲与歌单收藏、评论与点赞、登录后下载歌曲。 |
| 反馈处理 | 用户提交反馈并查看进度和回复，管理员按状态筛选、处理及回复。 |
| 内容运营 | 分页筛选和维护用户、歌手、歌曲、歌单及轮播图，支持用户启停、密码重置、歌单曲目关联、轮播图裁剪及启停，以及音源、封面与头像上传。 |
| 数据看板 | 展示用户、歌手、歌曲及歌单总数，统计歌曲类型和歌手分布，并按时间区间展示注册与反馈趋势。 |
| 界面适配 | 用户端支持亮暗主题及移动端布局，管理端使用统一的后台布局和品牌主题。 |

## 功能截图

以下图片来自项目的本地运行实例，使用演示账号展示交互，真实账号、联系方式、头像和私人评论／反馈已脱敏。图片按页面与操作分组，可展开查看，点击图片可打开原图。

### 用户端

| 首页 · 日间模式 | 首页 · 深色模式 |
| --- | --- |
| ![首页 · 日间模式](docs/screenshots/client/01-home-light.png) | ![首页 · 深色模式](docs/screenshots/client/02-home-dark.png) |

<details>
<summary>内容发现：曲库、歌手和歌单（5 张）</summary>

| 曲库与歌曲下载入口 | 歌手分类与搜索 |
| --- | --- |
| ![曲库与歌曲下载入口](docs/screenshots/client/03-library.png) | ![歌手分类与搜索](docs/screenshots/client/04-artists.png) |

| 歌手详情与作品 | 歌单分类与筛选 |
| --- | --- |
| ![歌手详情与作品](docs/screenshots/client/05-artist-detail.png) | ![歌单分类与筛选](docs/screenshots/client/06-playlists.png) |

| 歌单详情、收藏与播放 |   |
| --- | --- |
| ![歌单详情、收藏与播放](docs/screenshots/client/07-playlist-detail.png) |   |

</details>

<details>
<summary>统一搜索：歌曲、歌手与歌单（3 张）</summary>

| 歌曲搜索 | 歌手搜索 |
| --- | --- |
| ![歌曲搜索](docs/screenshots/client/08-search-songs.png) | ![歌手搜索](docs/screenshots/client/09-search-artists.png) |

| 歌单搜索 |   |
| --- | --- |
| ![歌单搜索](docs/screenshots/client/10-search-playlists.png) |   |

</details>

<details>
<summary>账号、收藏与反馈（10 张）</summary>

| 邮箱登录 | 邮箱验证码注册 |
| --- | --- |
| ![邮箱登录](docs/screenshots/client/11-login.png) | ![邮箱验证码注册](docs/screenshots/client/12-register.png) |

| 邮箱重置密码 | 喜欢的歌曲 |
| --- | --- |
| ![邮箱重置密码](docs/screenshots/client/13-reset-password.png) | ![喜欢的歌曲](docs/screenshots/client/14-favorite-songs.png) |

| 收藏的歌单 | 个人资料维护 |
| --- | --- |
| ![收藏的歌单](docs/screenshots/client/15-favorite-playlists.png) | ![个人资料维护](docs/screenshots/client/16-profile.png) |

| 提交意见反馈 | 反馈进度与管理员回复 |
| --- | --- |
| ![提交意见反馈](docs/screenshots/client/17-feedback-submit.png) | ![反馈进度与管理员回复](docs/screenshots/client/18-feedback-history.png) |

| 头像选择与裁剪 | 歌单评论与点赞 |
| --- | --- |
| ![头像选择与裁剪](docs/screenshots/client/24-avatar-crop.png) | ![歌单评论与点赞](docs/screenshots/client/25-playlist-comments.png) |

</details>

<details>
<summary>播放器、歌词与界面适配（5 张）</summary>

| 歌曲信息、评论与下载入口 | 同步歌词与悬停跳转播放 |
| --- | --- |
| ![歌曲信息、评论与下载入口](docs/screenshots/client/19-player-comments-download.png) | ![同步歌词与悬停跳转播放](docs/screenshots/client/20-synced-lyrics-seek.png) |

| 深色播放器 | 播放队列追加、排序与移除 |
| --- | --- |
| ![深色播放器](docs/screenshots/client/21-player-dark.png) | ![播放队列追加、排序与移除](docs/screenshots/client/22-playback-queue.png) |

| 启动加载界面 |
| --- |
| ![启动加载界面](docs/screenshots/client/26-startup-screen.png) |

</details>

### 管理端

运营看板展示内容总数、用户注册与反馈趋势，以及歌曲类型和歌手分布。

![运营统计与趋势看板](docs/screenshots/admin/02-dashboard.png)

<details>
<summary>登录与用户维护（4 张）</summary>

| 管理端登录 | 用户列表与筛选 |
| --- | --- |
| ![管理端登录](docs/screenshots/admin/01-login.png) | ![用户列表与筛选](docs/screenshots/admin/03-users.png) |

| 新增用户与头像选择 | 用户资料与头像编辑 |
| --- | --- |
| ![新增用户与头像选择](docs/screenshots/admin/04-user-create.png) | ![用户资料与头像编辑](docs/screenshots/admin/05-user-edit.png) |

</details>

<details>
<summary>歌手、歌曲与媒体管理（9 张）</summary>

| 歌手管理 | 新增歌手 |
| --- | --- |
| ![歌手管理](docs/screenshots/admin/07-artists.png) | ![新增歌手](docs/screenshots/admin/08-artist-create.png) |

| 编辑歌手 | 歌手头像裁剪 |
| --- | --- |
| ![编辑歌手](docs/screenshots/admin/09-artist-edit.png) | ![歌手头像裁剪](docs/screenshots/admin/10-artist-avatar.png) |

| 歌曲管理与歌手筛选 | 新增歌曲、封面与音源入口 |
| --- | --- |
| ![歌曲管理与歌手筛选](docs/screenshots/admin/11-songs.png) | ![新增歌曲、封面与音源入口](docs/screenshots/admin/12-song-create.png) |

| 编辑歌曲、封面与音源替换入口 | 音源选择、试听与上传 |
| --- | --- |
| ![编辑歌曲、封面与音源替换入口](docs/screenshots/admin/13-song-edit.png) | ![音源选择、试听与上传](docs/screenshots/admin/14-song-audio-upload.png) |

| 已有音源预览 |   |
| --- | --- |
| ![已有音源预览](docs/screenshots/admin/15-song-preview.png) |   |

</details>

<details>
<summary>歌单与反馈处理（6 张）</summary>

| 歌单管理 | 新增歌单与封面选择 |
| --- | --- |
| ![歌单管理](docs/screenshots/admin/16-playlists.png) | ![新增歌单与封面选择](docs/screenshots/admin/17-playlist-create.png) |

| 编辑歌单与封面替换 | 歌单封面裁剪 |
| --- | --- |
| ![编辑歌单与封面替换](docs/screenshots/admin/18-playlist-edit.png) | ![歌单封面裁剪](docs/screenshots/admin/19-playlist-cover.png) |

| 反馈列表与处理状态 | 反馈处理与回复 |
| --- | --- |
| ![反馈列表与处理状态](docs/screenshots/admin/20-feedbacks.png) | ![反馈处理与回复](docs/screenshots/admin/21-feedback-reply.png) |

</details>

<details>
<summary>轮播图管理（3 张）</summary>

| 轮播图列表与启停入口 | 新增轮播图、选择本地图片与裁剪 |
| --- | --- |
| ![轮播图列表与启停入口](docs/screenshots/admin/22-banners.png) | ![新增轮播图、选择本地图片与裁剪](docs/screenshots/admin/23-banner-create-crop.png) |

| 编辑轮播图与替换图片 |   |
| --- | --- |
| ![编辑轮播图与替换图片](docs/screenshots/admin/24-banner-edit-crop.png) |   |

</details>

<details>
<summary>系统配置与异常页面（4 张）</summary>

| 系统主题与布局配置 | 403 无权限页面 |
| --- | --- |
| ![系统主题与布局配置](docs/screenshots/admin/28-system-settings.png) | ![403 无权限页面](docs/screenshots/admin/25-error-403.png) |

| 404 页面不存在 | 500 服务异常页面 |
| --- | --- |
| ![404 页面不存在](docs/screenshots/admin/26-error-404.png) | ![500 服务异常页面](docs/screenshots/admin/27-error-500.png) |

</details>

## 技术栈与模块

| 模块 | 主要技术 | 本地地址 |
| --- | --- | --- |
| [用户端](joker-music-client/) | Vue 3、TypeScript、Pinia、Vite、HTMLAudioElement | `http://localhost:8090` |
| [管理端](joker-music-admin/) | Vue 3、TypeScript、Element Plus、ECharts、Vite | `http://localhost:8089` |
| [后端](joker-music-server/) | Java 17、Spring Boot 3、MyBatis-Plus、MySQL、Redis、MinIO | `http://localhost:8080` |

两个前端通过 Axios 调用 REST API。后端按 Controller、Service 和 Mapper 分层。MySQL 保存业务记录、内容关联及媒体 URL，Redis 保存登录 Token、邮箱验证码及部分查询缓存，MinIO 存储音频、封面、头像和轮播图。

## 关键实现

- **搜索与播放队列**，将歌曲、歌手和歌单整合到统一入口，用 `Promise.allSettled` 并发请求三类结果，单类请求失败时仍可展示其他结果。播放队列使用 Pinia 管理，追加歌曲时保留当前曲目，缺少音源地址时按歌曲 ID 查询详情并补齐。[搜索页面](joker-music-client/src/pages/search/index.vue) · [播放器](joker-music-client/src/hooks/useAudioPlayer.ts)
- **同步歌词**的查询与播放联动。服务端优先读取已有歌词，缺失时按歌名、歌手和时长匹配 LRCLIB，遇到临时失败时重试一次。前端随播放进度高亮并滚动当前歌词。[歌词服务](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/LyricsService.java)
- **媒体上传、替换与下载**流程，涵盖管理端表单、Spring 文件接口、MinIO 对象上传和 MySQL 引用更新。歌曲表单支持试听和读取时长，替换音源时保存新地址及歌曲时长，并清理旧对象。下载接口校验登录状态后返回限时预签名 URL，浏览器直接从 MinIO 下载音频。[歌曲服务](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/impl/SongServiceImpl.java) · [对象存储服务](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/impl/MinioServiceImpl.java)
- 在**反馈处理与趋势统计**方面，我将用户反馈、管理员处理及回复接入前后台，支持待处理、处理中和已处理三个状态。看板根据实际注册时间与反馈提交时间按日或月聚合，无记录的区间补零，前端提供近 30 天、近 90 天及近 12 个月切换。[反馈服务](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/impl/FeedbackServiceImpl.java) · [趋势统计服务](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/DashboardStatisticsService.java)
- 为完成**环境与数据联调**，我整理了三端启动配置、SQL 初始化与迁移脚本，以及 MySQL 和 MinIO 演示数据的恢复步骤，便于在本地复现从后台上架歌曲到用户端搜索、播放和下载的流程。

## 其他核心业务设计

- 在**账号与角色校验**流程中，后端拦截器检查 JWT 和 Redis 中的 Token 状态，并根据角色限制访问路径。退出登录时移除对应的 Redis Token。[登录拦截器](joker-music-server/src/main/java/cn/edu/seig/jokermusic/interceptor/LoginInterceptor.java)
- **首页推荐**从用户收藏的歌曲或歌单提取曲风，优先返回风格匹配的内容，排除已收藏项和重复项。匹配结果不足时随机补齐，游客和无相关收藏的用户使用随机推荐。[歌曲推荐](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/impl/SongServiceImpl.java) · [歌单推荐](joker-music-server/src/main/java/cn/edu/seig/jokermusic/service/impl/PlaylistServiceImpl.java)

## 歌曲数据包下载

**[夸克网盘：joker-music-data.zip](https://pan.quark.cn/s/befb2d3b3ba3)**

数据包包含歌曲音源、歌曲封面、歌手图片、歌单封面和轮播图等媒体资源；数据库结构及初始化数据使用仓库内的 [joker_music.sql](joker-music-server/sql/joker_music.sql)。恢复时保留压缩包内的目录层级和文件名，具体步骤见下文“本地运行”。媒体资源不随 Git 仓库分发。

## 本地运行

1. 准备 JDK 17、Node.js 20.9+（20.x）或 22.x、pnpm 9、MySQL 8、Redis 和 MinIO。
2. 创建空数据库 `vibe_music`，导入初始化脚本。脚本含 `DROP TABLE IF EXISTS`，已有环境先备份并按需执行对应迁移脚本。[初始化 SQL](joker-music-server/sql/joker_music.sql) · [迁移脚本](joker-music-server/sql/)
3. 下载 [歌曲及图片数据包 joker-music-data.zip（夸克网盘）](https://pan.quark.cn/s/befb2d3b3ba3)。在 MinIO 创建 Bucket，并通过本地未跟踪的环境变量配置 `MINIO_BUCKET`。解压后将 `songs/`、`songCovers/`、`artists/`、`playlists/`、`banners/`、`users/` 上传至 Bucket 根目录，保留目录和文件名。媒体文件不提交到 GitHub；数据库结构请使用上一步的 SQL 脚本恢复。
4. 将 [后端环境变量模板](joker-music-server/.env.example) 复制为本地未跟踪的 `joker-music-server/.env`，填写 MySQL、Redis、MinIO、JWT 和 SMTP 配置；前后端 API 地址分别参考 [用户端模板](joker-music-client/.env.example) 和 [管理端模板](joker-music-admin/.env.example)。初始化首个管理员时临时开启 `ADMIN_REGISTRATION_ENABLED`，完成后关闭。真实凭据、运行日志和媒体数据均不应提交到 GitHub。

从项目根目录打开三个 PowerShell 终端，先启动后端，再启动两个前端。

```powershell
# 后端
Set-Location joker-music-server
.\mvnw.cmd spring-boot:run
```

```powershell
# 用户端
Set-Location joker-music-client
pnpm install --frozen-lockfile
pnpm dev
```

```powershell
# 管理端
Set-Location joker-music-admin
pnpm install --frozen-lockfile
pnpm dev
```

两个前端默认连接本机 `8080` 端口。后端地址变化时，在两端本地环境变量中设置 `VITE_APP_BASE_API`。[用户端模板](joker-music-client/.env.example) · [管理端模板](joker-music-admin/.env.example)

### 构建与演示

- 在两个前端目录分别运行 `pnpm build`，产物位于各自的 `dist/`。
- 在后端目录运行 `.\mvnw.cmd -DskipTests package` 打包。启动测试所需服务后，可运行 `.\mvnw.cmd test`。仓库包含歌词匹配与重试、邮箱验证码、反馈状态和趋势统计等测试。[后端测试](joker-music-server/src/test/java/)
- 演示时先用管理端新增歌曲、上传封面和 MP3，再到用户端搜索歌曲并加入播放队列。登录后可以演示收藏、评论和下载，也可以提交一条反馈，在管理端回复后回到用户端查看结果。

## 开源来源与素材

Joker Music 的用户端和后端在 MIT 许可的已有音乐项目代码上迭代，管理端沿用 vue-pure-admin 基础布局。各模块保留原始版权声明和许可证。[用户端许可](joker-music-client/LICENSE) · [管理端许可](joker-music-admin/LICENSE) · [后端许可](joker-music-server/LICENSE)

演示音频、图片和歌词的使用与分发以各自的授权条件为准。
