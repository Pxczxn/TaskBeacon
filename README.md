# TaskBeacon

在 Minecraft 中实时提醒你 Cursor、WorkBuddy、Codex 等 AI 应用的任务状态。纯客户端 mod，单人和多人可用。

## 功能

- **三种提醒**（可在游戏内配置各自开关）：
  - 右上角 Toast 弹窗（三行：应用 / 任务 / 情况）
  - 聊天栏单行记录（可回溯）
  - 屏幕中央大字标题
- **动态状态**：`已完成`（任务完成）/ `等待你的输入`（应用需要确认或提供信息）
- **应用白名单**：逗号分隔（如 `cursor,workbuddy`），留空允许所有
- **安全**：HTTP 仅绑定 `127.0.0.1`，可选访问令牌，事件 ID 去重防重复投递

## 安装

1. 将 `taskbeacon-neo-0.1.0-1.21.1.jar` 放入 `.minecraft/mods/`（NeoForge 1.21.1 / Java 21）
2. 启动游戏，mod 会监听 `http://127.0.0.1:18921/notify`

配置入口：模组列表 → TaskBeacon → 配置 → 修改（端口、令牌、提醒开关、白名单；端口与令牌改动需重启游戏）。

## 接入 AI 应用

统一通知脚本：`notify.ps1`（Windows PowerShell，建议放到 `~/.taskbeacon/notify.ps1`）。脚本从 stdin 读 JSON，提取应用名与任务描述，POST 给 mod。

### WorkBuddy

在 `~/.workbuddy/settings.json` 的 `hooks` 字段添加：

```json
{
  "hooks": {
    "Stop": [{ "hooks": [{ "type": "command", "command": "powershell.exe -NoProfile -ExecutionPolicy Bypass -File \"C:/Users/admin/.taskbeacon/notify.ps1\" -App WorkBuddy", "timeout": 10 }] }],
    "Notification": [{ "hooks": [{ "type": "command", "command": "powershell.exe -NoProfile -ExecutionPolicy Bypass -File \"C:/Users/admin/.taskbeacon/notify.ps1\" -App WorkBuddy -Status needs_input", "timeout": 10 }] }]
  }
}
```

### Cursor

在 `~/.cursor/hooks.json` 配置 `stop` 事件调用同一脚本（示例见 `hooks/cursor-hooks.example.json`）。

### 自定义 webhook

任何应用按 JSON 格式 POST 即可接入，不绑定具体厂商：

```bash
curl -X POST http://127.0.0.1:18921/notify \
  -H "Content-Type: application/json" \
  -d '{"app":"myapp","task":"部署完成","id":"job-42","status":"completed"}'
```

- `status` 支持 `completed` / `needs_input`（缺省 `completed`）
- `id` 用于去重，相同 id 的事件只提醒一次

## 注意事项

- **不要开多个游戏实例**：HTTP 端口只有 18921 一个，第二个实例会绑定失败（不崩溃，但收不到提醒）
- `notify.ps1` 必须保持 **UTF-8 带 BOM** 编码（PowerShell 5.1 的要求）
- 脚本会自动过滤 AI 回复里的元信息（能力标注、skill 调用记录等），只显示正文关键信息

## 构建

```bash
./gradlew build verifyCommon   # 构建 + 纯 Java 核心自测（10 项断言）
./gradlew runClient            # 启动开发客户端
```

## 架构

```
common/   纯 Java 核心：HTTP 服务、事件模型、去重队列、配置模型（无 MC 依赖，便于移植）
neoforge/ NeoForge 适配层：客户端入口、tick 轮询、Toast/聊天/标题渲染、配置界面
hooks/    通知脚本与各应用接入示例
qa/       独立自测程序（./gradlew verifyCommon）
```

后续加 Fabric / Forge 支持只需新增适配模块，common 核心一行不改。

## 许可

MIT
