<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="app-shell">
    <nav class="top-nav">
      <RouterLink to="/" class="brand">MediMind Web</RouterLink>
      <div class="links">
        <RouterLink to="/">对话调试</RouterLink>
        <RouterLink to="/about">关于</RouterLink>
      </div>
    </nav>
    <main>
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
  background: linear-gradient(180deg, #ecfeff 0%, #f8fafc 220px);
}

.top-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid #e2e8f0;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(8px);
  position: sticky;
  top: 0;
  z-index: 10;
}

.brand {
  font-weight: 700;
  color: #0f766e;
  text-decoration: none;
}

.links {
  display: flex;
  gap: 16px;
}

.links a {
  color: #475569;
  text-decoration: none;
}

.links a.router-link-active {
  color: #0f766e;
  font-weight: 600;
}
</style>
