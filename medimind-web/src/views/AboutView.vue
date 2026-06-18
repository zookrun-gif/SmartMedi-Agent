<script setup lang="ts">
import { isMockMode } from '@/api/chat'
</script>

<template>
  <div class="about">
    <h1>MediMind Web</h1>
    <p>Vue 3 + Vite + TypeScript + Pinia + Vue Router</p>

    <section>
      <h2>接口模式</h2>
      <p>
        当前：
        <strong>{{ isMockMode() ? 'Mock（前端模拟 SSE）' : '真实 API（代理到 localhost:8080）' }}</strong>
      </p>
      <ul>
        <li>Mock：默认开启，修改 <code>.env.development</code> 中 <code>VITE_USE_MOCK=true</code></li>
        <li>真实 API：复制 <code>.env.development.local.example</code> 为 <code>.env.development.local</code>，设置 <code>VITE_USE_MOCK=false</code></li>
      </ul>
    </section>

    <section>
      <h2>后端接口</h2>
      <pre>POST /api/wechat/chat/stream
Content-Type: application/json
Accept: text/event-stream</pre>
    </section>
  </div>
</template>

<style scoped>
.about {
  max-width: 720px;
  margin: 0 auto;
  padding: 32px 16px;
}

h1 {
  color: #0f766e;
}

section {
  margin-top: 24px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #fff;
}

pre {
  background: #0f172a;
  color: #e2e8f0;
  padding: 12px;
  border-radius: 8px;
  overflow-x: auto;
}
</style>
