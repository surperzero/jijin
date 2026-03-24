<script setup lang="ts">
import type { AuthUser } from '@/types/auth'

const props = defineProps<{
  title: string
  user: AuthUser | null
}>()

const emit = defineEmits<{
  'toggle-sidebar': []
  logout: []
}>()
</script>

<template>
  <header class="header surface">
    <div class="header-start">
      <button
        class="menu-btn"
        @click="emit('toggle-sidebar')"
      >
        菜单
      </button>
      <div>
        <p class="page-eyebrow">
          当前工作台
        </p>
        <h2 class="header-title">
          {{ props.title }}
        </h2>
      </div>
    </div>

    <div class="header-end">
      <div class="status-chip">
        <span class="status-dot" />
        核心服务已接通
      </div>
      <div class="user-pill">
        <strong>{{ props.user?.nickname || props.user?.username || '访客' }}</strong>
        <span>{{ props.user?.role === 1 ? '管理员' : '成员' }}</span>
      </div>
      <button
        class="btn secondary"
        @click="emit('logout')"
      >
        退出登录
      </button>
    </div>
  </header>
</template>

<style scoped>
.header {
  margin: 18px 18px 0;
  padding: 18px 22px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
}

.header-start,
.header-end {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-title {
  font-size: 1.55rem;
}

.status-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 999px;
  color: var(--teal);
  background: rgba(15, 118, 110, 0.12);
  font-weight: 700;
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: var(--teal);
  box-shadow: 0 0 0 6px rgba(15, 118, 110, 0.12);
}

.user-pill {
  display: grid;
  gap: 4px;
  padding: 10px 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
}

.user-pill span {
  color: var(--muted);
  font-size: 13px;
}

.menu-btn {
  display: none;
  border: 0;
  border-radius: 999px;
  padding: 12px 14px;
  background: rgba(24, 35, 48, 0.08);
  color: var(--heading);
  font-weight: 700;
}

@media (max-width: 1080px) {
  .header {
    margin: 12px 12px 0;
    padding: 16px;
    flex-direction: column;
    align-items: stretch;
  }

  .header-start,
  .header-end {
    justify-content: space-between;
    flex-wrap: wrap;
  }

  .menu-btn {
    display: inline-flex;
  }
}
</style>
