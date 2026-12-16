# 按模块维护 GitHub

[开发方案](README.md) · [模块清单](modules.md)

## 本轮 M00

只提交根 README 的导航和本目录四份 Markdown。已有 Git 基线为 `1eea669`。以下 PowerShell 命令供维护者在仓库根目录执行，不会自动执行。执行前检查状态，已有暂存内容需先单独处理。

```powershell
git status --short
git switch -c codex/m00-v2-plan
git add -- README.md docs/v2/README.md docs/v2/modules.md docs/v2/contracts.md docs/v2/delivery.md
git diff --cached --check
git diff --cached --stat
git diff --cached
git commit -m "docs: 确定 Joker Music V2 精简架构与分模块验收计划"
git push -u origin codex/m00-v2-plan
```

在 GitHub 创建目标为 main 的 PR，核对 Files changed 只有 5 个文档。合并后再从最新 main 开始 M01。若分支已经存在，切换到已有分支即可。若检查结果包含其他工作，停止提交并先分离改动。

## 以后每个模块怎么交付

1. **确定范围**　在 GitHub 为当前模块建立 Issue，粘贴模块目标、非目标、前置条件和验收清单。一次只处理一项。
2. **从最新主线开始**　确认工作区没有会混入当前模块的修改。先同步 main，再创建对应分支。下面以 M01 为例。
3. **完成一次可验证的变化**　相关的接口、迁移、页面、异常用例和说明一起交付。需要多次提交时，按真实变化拆分。不要制造空提交或修改历史日期。
4. **交给维护者**　开发助手提供文件清单、运行命令、测试结果、未验证项、建议提交信息和 PR 描述。在维护者要求前不自动 commit、push、合并、发布标签或进入下一模块。
5. **合并后更新**　合并到 main 后记录 PR 链接和测试证据，关闭对应 Issue。下一模块的 PR 可一并回填上一模块链接，避免为了更新链接单独制造提交。所有模块验收通过才发布对应版本。

```powershell
git status --short --branch
git switch main
git pull --ff-only origin main
git switch -c codex/m01-baseline
```

完成开发后只暂存当前模块的文件。用 `git diff --cached --check`、`git diff --cached --stat` 和 `git diff --cached` 复核后再提交。禁止将本地环境文件、媒体、数据库快照、日志、构建产物及无关的 output、tmp 目录一起上传。

## 可复用的 PR 描述

```markdown
## Mxx · 模块名称
关联 Issue #…

### 变更
- 用户或管理员现在可以完成什么操作
- 涉及哪些页面、接口、事件和数据表
- 哪些功能留待下一模块

### 验收记录
- [ ] 正常流程，附命令、结果或脱敏截图
- [ ] 异常与重复操作，附实际结果
- [ ] 上一版本核心功能回归
- [ ] 数据迁移与回退路径已核对，或注明不涉及
- [ ] README 与模块进度已更新

### 未验证项和风险
列出限制、受影响范围以及恢复步骤。
```

## 验证和回退

- 现有后端单测可在项目根目录运行以下命令。它只验证指定的四个测试类，不能代替完整集成测试。

```powershell
Push-Location joker-music-server
try {
    .\mvnw.cmd "-Dtest=DashboardStatisticsServiceTest,LyricsServiceTest,FeedbackServiceImplTest,UserServiceEmailVerificationTest" test
    if ($LASTEXITCODE -ne 0) { throw "后端单元测试失败" }
} finally {
    Pop-Location
}
```

- 变更前端时分别在对应目录执行 `pnpm install --frozen-lockfile` 和 `pnpm build`，补充受影响页面的操作记录。自动化测试将按模块增加接口、真实依赖集成与端到端用例。
- Lite 只启动音乐开发依赖，Core 增加网关、交易、会员、Nacos 和 RabbitMQ，Full 增加双端和完整演示配置。环境未就绪时如实记录，不将构建成功写成运行成功。
- 数据迁移前在隔离环境验证备份可恢复，核对库名、媒体路径和版本。现有初始化脚本会重建表，不可对在用库重放。存量库先核对结构再接入 Flyway 基线。已执行脚本只追加修正版本。
- 回退代码优先使用可审查的 revert PR。若涉及数据库、已发送消息或已产生的订单，先停相关写入并核对兼容性，单独制定补偿或前向修复方案。代码回退不会自动恢复业务数据。
