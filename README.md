# SimpleVoice-Geyser THMC Fork

这是 [TheodoreMeyer/SimpleVoice-Geyser](https://github.com/TheodoreMeyer/SimpleVoice-Geyser) 的 THMC 维护分支。

这个 fork 主要面向 Geyser/Floodgate 基岩版玩家，通过网页接入 Simple Voice Chat，并补充了安全加固、中文支持、反向代理路径支持和移动端兼容修复。

## 主要改动

- 中文支持
  - Web 页面支持中英文，默认跟随浏览器语言。
  - Geyser 表单、进服提示、密码提示支持 `client.language: zh_cn`。
- 移动端兼容
  - 支持网页先登录，等待基岩客户端重新进入服务器后自动接上语音桥。
  - 基岩客户端临时掉线时，网页保持等待并自动恢复。
  - 等待期间保持浏览器音频链路，减少 iOS/Android 切应用后麦克风无法恢复的问题。
  - WebSocket 网络抖动触发自动重连时，不再释放浏览器麦克风。
  - WebSocket 普通网络错误不再直接停止自动重连。
  - 增加前端 heartbeat，降低空闲连接被代理或浏览器断开的概率。
- 设备选择修复
  - 页面加载时请求一次音频权限并立刻释放临时流，用于解锁完整设备列表。
  - 提供“授权/刷新设备”按钮用于手动刷新麦克风/扬声器列表。
  - 支持 `/voice/` 子路径部署。
- Web 端体验
  - 支持保存登录凭据到浏览器本地存储。
  - 支持语音触发阈值调节，也可以关闭阈值，改为持续发送。
  - Web 页面显示网页会话、Minecraft 客户端、语音桥和 Web Chat 状态。
  - 已登录 Web 会话会显示到游戏内 Tab 列表 footer；对应玩家在线时玩家列表名会带 `[Web]` 标记。
- 安全加固
  - Jetty 默认绑定 `127.0.0.1`。
  - WebSocket Origin 校验。
  - WebSocket 文本、音频帧大小限制。
  - 登录失败限速。
  - 默认要求 Bedrock 玩家。
  - 默认关闭 Web 聊天。
  - 静态资源响应增加基础安全头和 CSP。
  - 移除网页聊天的 `player.chat()` 调用，改为受控广播。
  - Web Chat 支持离线账号权限检查，允许授权用户在 Minecraft 客户端不在线时查看和发送网页聊天。
  - Web 聊天过滤 Minecraft 颜色码和控制字符。
  - Fabric 权限检查失败时改为仅 OP 兜底。
- 权限改动
  - `svg.vc.join`：允许使用网页语音。
  - `svg.vc.bypassbedrock`：在 `client.requireBedrock: true` 时允许绕过 Bedrock-only 限制。
  - `svg.vc.webchat`：允许从网页发送 Minecraft 聊天消息。
  - `svg.vc.group`：允许使用群组功能。
  - `svg.vc.group.create`：允许创建群组。
  - `svg.vc.group.type`：允许创建非 open 类型群组。
  - `svg.vc.group.type.isolated`：允许创建 isolated 群组。
  - `svg.vc.group.setpersistent`：允许创建常驻群组。
- 其他修复
  - 修复 group 创建权限拼写问题。
  - 修复重连后被默认 `Svg` group 覆盖的问题，优先恢复掉线前 group。
  - 加入 `slf4j-nop`，避免 Jetty/SLF4J 警告刷到 Paper 的 STDERR。

## 构建

需要 Java 21。

```bash
./gradlew build
```

构建产物位于：

```text
spigot/build/libs/Svg-Spigot-0.1.1-DEV.jar
fabric/build/libs/Svg-Fabric-0.1.1-DEV.jar
```

## 推荐配置

现有配置文件不会被插件自动覆盖。升级本 fork 后，建议手动检查并补齐：

```yaml
client:
  vctimeout: 120
  idletimeout: 2
  requireBedrock: true
  useEmoteForSVG: false
  webChatEnabled: false
  language: zh_cn

server:
  port: 8101
  bind-address: 127.0.0.1
  security:
    allowedOrigins: []
    maxBinaryMessageBytes: 1920
    maxAuthFailuresPerMinute: 5
    authLockoutMinutes: 5
```

说明：

- `client.vctimeout` 建议在移动端环境设大一些，例如 `120` 秒。
- `client.requireBedrock: true` 时，只有 Bedrock/Floodgate 玩家能使用网页语音；拥有 `svg.vc.bypassbedrock` 的玩家可绕过。
- `client.webChatEnabled: true` 只是总开关，玩家还需要 `svg.vc.webchat` 才能从网页发聊天。
- `server.security.allowedOrigins: []` 表示允许同 host 来源，适合 NGINX 反代到同域 `/voice/`。
- 只有开发测试时才建议使用 `allowedOrigins: ["*"]`。

## LuckPerms 示例

允许普通基岩玩家使用网页语音：

```text
/lp group default permission set svg.vc.join true
```

允许指定用户绕过 Bedrock-only 限制：

```text
/lp user <name> permission set svg.vc.bypassbedrock true
```

允许指定用户使用网页聊天：

```text
/lp user <name> permission set svg.vc.webchat true
```

允许使用群组：

```text
/lp group default permission set svg.vc.group true
/lp group default permission set svg.vc.group.create true
```

## NGINX 反向代理

示例：将插件 Web 服务挂到 `https://mc.example.com/voice/`。

```nginx
map $http_upgrade $connection_upgrade {
    default upgrade;
    ''      close;
}

server {
    listen 443 ssl http2;
    server_name mc.example.com;

    ssl_certificate     /path/to/fullchain.pem;
    ssl_certificate_key /path/to/privkey.pem;

    location = /voice {
        return 301 /voice/;
    }

    location ^~ /voice/ {
        proxy_pass http://127.0.0.1:8101/;

        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;

        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-Host $host;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Real-IP $remote_addr;

        proxy_read_timeout 300s;
        proxy_send_timeout 300s;
        proxy_buffering off;
    }
}
```

注意 `location ^~ /voice/`，它可以避免 Blessing Skin 或其他站点里的静态资源正则 location 抢走 `/voice/css/...`、`/voice/js/...`。

## 使用方式

1. 进入服务器。
2. 使用 `/svg pswd` 打开基岩版表单设置密码，或使用 `/svg pswd <password>` 设置密码。
3. 打开 Web 页面，例如 `https://mc.example.com/voice/`。
4. 选择麦克风/扬声器。
5. 输入 Minecraft 用户名和 SVG 密码后加入。

建议基岩玩家优先使用 `/svg pswd` 表单，不要把密码直接写进命令。某些服务端会记录完整命令行，`/svg pswd <password>` 可能出现在控制台或审计日志中。

## Web Chat 与离线使用

Web Chat 分为两个开关：

- 服务端配置：`client.webChatEnabled: true`
- 玩家权限：`svg.vc.webchat`

当玩家通过网页认证，且拥有 `svg.vc.webchat` 权限时，即使 Minecraft 客户端暂时不在线，也可以在网页中查看和发送 Web Chat。Web Chat 只做受控广播，不执行玩家命令，也不会调用 `player.chat()`。

网页语音仍然依赖 Simple Voice Chat 的服务器端连接。也就是说，只有当对应 Minecraft 客户端在线并且 Simple Voice Chat 连接已经建立后，网页语音才能真正接入语音频道。Minecraft 客户端离线时，网页会保持等待状态；如果 Web Chat 可用，页面会提示聊天仍可用。

## 游戏内 Tab 在线显示

Spigot/Paper 端会通过 Bukkit API 显示 Web 会话在线状态：

- 如果账号的 Web 页面已登录，所有在线玩家按 Tab 时会在 footer 看到 `Web 在线: <name>`。
- 如果同一个账号的 Minecraft 客户端也在线，玩家列表名会显示为 `[Web] <name>`。
- 插件关闭、网页断开或账号下线时会恢复原有 Tab 名称和 footer。

当前没有伪造“离线网页玩家”的 Tab 列表行。那需要 NMS/ProtocolLib 发包，跨版本维护成本较高。

## 移动端说明

iOS/Safari 和部分 Android 浏览器会在后台暂停 JavaScript、WebSocket 或麦克风采集。这个 fork 已经做了以下兼容：

- 点加入后保持音频链路。
- 基岩客户端离线时网页进入等待状态。
- 回到前台后自动重连。
- 自动重连期间不会主动关闭浏览器麦克风。
- 小窗/分屏模式通常比完全切后台更稳定。

如果 iOS 完全杀掉后台网页，这是系统限制，插件无法完全绕过。

## 常见问题

### 网页显示“等待 Minecraft 客户端加入”是什么意思？

网页账号已经认证成功，但服务器没有看到同 UUID 的 Minecraft 玩家在线。此时 Web Chat 可能可用，但语音不能真正接入 Simple Voice Chat。进入游戏后，插件会自动尝试接上语音桥。

### 网页显示“等待 Simple Voice Chat 连接”是什么意思？

Minecraft 玩家已经在线，但 Simple Voice Chat 的服务器端连接还没有完成。通常等客户端语音连接完成后会自动恢复。

### 网络断开时麦克风为什么还亮着？

这是预期行为。自动重连期间网页会保留麦克风权限和音频链路，避免移动端或浏览器重新申请权限失败。手动点击“离开”或发生致命认证错误时，麦克风仍会关闭。

### 为什么有时只能看到默认麦克风？

浏览器在未获得音频权限前通常会隐藏真实设备名称和完整设备 ID。页面加载时会请求一次音频权限并释放临时流，也可以点击“授权/刷新设备”重新枚举。

## 变更记录

### THMC fork

- `18befba`：修复空 Tab footer 导致 PlayerJoinEvent NPE 的问题。
- `959efd1`：自动重连期间保持麦克风活跃。
- `adaa9de`：游戏内 Tab 显示 Web 会话在线状态。
- `723d183`：Web 页面显示网页、Minecraft、语音和 Web Chat 状态。
- `f1efdda`：离线 Web 会话使用 LuckPerms 检查账号权限。
- `a4eca11`：加入 `svg.vc.bypassbedrock` 和 `svg.vc.webchat` 权限。
- `49e5566`：安全加固、中文支持、移动端等待重连、设备选择和 `/voice/` 反代路径支持。

### 相对上游的重要默认值

- `client.requireBedrock: true`
- `client.useEmoteForSVG: false`
- `client.webChatEnabled: false`
- `server.bind-address: 127.0.0.1`
- `server.security.allowedOrigins: []`

## 依赖

- [GeyserMC](https://geysermc.org)
- [Floodgate](https://geysermc.org)
- [Simple Voice Chat](https://modrepo.de/minecraft/voicechat/overview)
- [Jetty](https://jetty.org)
- [jBCrypt](https://www.mindrot.org/projects/jBCrypt/)

## 上游

原项目：

```text
https://github.com/TheodoreMeyer/SimpleVoice-Geyser
```

本 fork 会按 THMC 服务器需求维护，不保证所有改动适合直接提交上游。
