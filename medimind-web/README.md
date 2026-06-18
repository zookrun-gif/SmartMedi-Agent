# MediMind Web

Vue 3 官方脚手架（create-vue）+ TypeScript + Pinia + Vue Router，用于调试医院数字分诊 SSE 对话接口。

## 快速开始

```bash
cd medimind-web
npm install
npm run dev
```

浏览器访问：http://localhost:5173

## 两种接口模式

### 1. Mock 模式（默认）

无需启动后端，前端模拟 SSE 流式回复。

`.env.development`：

```env
VITE_USE_MOCK=true
```

### 2. 真实 API 模式

联调 Spring Boot 后端（`localhost:8080`）：

```bash
cp .env.development.local.example .env.development.local
```

`.env.development.local`：

```env
VITE_USE_MOCK=false
```

确保后端已启动，Vite 会将 `/api` 代理到 `http://localhost:8080`。

## 项目结构

```
src/
  api/          # 统一 API 入口（Mock / 真实切换）
  mock/         # Mock SSE 模拟数据
  stores/       # Pinia 状态
  types/        # TypeScript 类型
  utils/        # SSE 解析工具
  views/        # 页面（ChatView 对话调试台）
```

## 对接接口

```
POST /api/wechat/chat/stream
```

请求体：

```json
{
  "sessionId": "session-xxx",
  "userId": "mock-openid-001",
  "message": "我想预约明天上午内科的号",
  "patientName": "张三",
  "patientPhone": "13800138000"
}
```

SSE 事件：`message`（token 流）→ `done`（结束）
