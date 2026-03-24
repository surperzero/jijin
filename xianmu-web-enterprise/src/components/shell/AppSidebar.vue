<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import type { NavItem } from '@/types/domain'
import { useUserStore } from '@/stores/user'

const props = defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  close: []
}>()

const route = useRoute()
const userStore = useUserStore()

const nav = computed<NavItem[]>(() => [
  { label: '总览看板', to: '/overview' },
  { label: '市场雷达', to: '/market' },
  { label: '组合台账', to: '/portfolio' },
  { label: '目标系统', to: '/goals' },
  { label: '家庭协同', to: '/family' },
  { label: 'AI 投研台', to: '/ai', badge: '在线' },
  { label: '社区脉搏', to: '/social' },
  { label: '资讯信号', to: '/news' },
  { label: '系统设置', to: '/settings' },
  ...(userStore.userInfo?.role === 1 ? [{ label: '管理控制台', to: '/admin', badge: '运营' }] : []),
])
</script>

<template>
  <aside
    class="sidebar"
    :class="{ open: props.open }"
  >
    <div class="brand-row">
      <div class="brand-mark">
        <span>X</span>
      </div>
      <div>
        <p class="brand-kicker">
          仙木
        </p>
        <h1 class="brand-title">
          投资指挥台
        </h1>
      </div>
      <button
        class="close-btn"
        @click="emit('close')"
      >
        关闭
      </button>
    </div>

    <p class="brand-copy">
      新前端不再是通用后台壳子，而是面向投资运营、风险判断和跨模块协同的统一作战界面。
    </p>

    <nav class="nav-list">
      <RouterLink
        v-for="item in nav"
        :key="item.to"
        :to="item.to"
        class="nav-item"
        :class="{ active: route.path === item.to }"
        @click="emit('close')"
      >
        <span>{{ item.label }}</span>
        <span
          v-if="item.badge"
          class="nav-badge"
        >{{ item.badge }}</span>
      </RouterLink>
    </nav>

    <div class="sidebar-promo">
      <p class="page-eyebrow">
        重构方向
      </p>
      <h3>把产品做成投研操作台，而不是后台模板。</h3>
      <p>
        更强的信息层级、更稳定的阅读节奏、更克制的材质语言，让页面看起来像真实业务系统。
      </p>
    </div>
  </aside>
</template>

<style scoped>
.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 28px;
  color: #f7f5ef;
  background:
    radial-gradient(circle at top, rgba(205, 163, 73, 0.2), transparent 26%),
    linear-gradient(180deg, #101820 0%, #182532 45%, #111a24 100%);
  overflow: auto;
}

.brand-row {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 14px;
  align-items: center;
}

.brand-mark {
  width: 54px;
  height: 54px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  color: #fff3e7;
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
  background: linear-gradient(135deg, #de6c3e, #cda349);
}

.brand-kicker {
  color: rgba(255, 245, 239, 0.7);
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.brand-title {
  color: #fffaf3;
  font-size: 1.4rem;
}

.close-btn {
  display: none;
  border: 0;
  background: transparent;
  color: rgba(255, 245, 239, 0.72);
}

.brand-copy {
  margin-top: 20px;
  color: rgba(255, 245, 239, 0.76);
  line-height: 1.7;
}

.nav-list {
  display: grid;
  gap: 10px;
  margin-top: 28px;
}

.nav-item {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  padding: 14px 16px;
  border-radius: 18px;
  color: rgba(255, 245, 239, 0.82);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid transparent;
  transition: transform 160ms ease, background 160ms ease, border-color 160ms ease;
}

.nav-item:hover,
.nav-item.active {
  transform: translateX(2px);
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(222, 108, 62, 0.34);
}

.nav-badge {
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 12px;
  font-weight: 700;
  background: rgba(205, 163, 73, 0.18);
  color: #f7dba4;
}

.sidebar-promo {
  margin-top: 28px;
  padding: 20px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.sidebar-promo h3 {
  margin-top: 8px;
  color: #fffaf3;
}

.sidebar-promo p:last-child {
  margin-top: 10px;
  color: rgba(255, 245, 239, 0.74);
  line-height: 1.7;
}

@media (max-width: 1080px) {
  .sidebar {
    position: fixed;
    inset: 0 auto 0 0;
    width: min(88vw, 320px);
    z-index: 20;
    transform: translateX(-100%);
    transition: transform 180ms ease;
  }

  .sidebar.open {
    transform: translateX(0);
  }

  .close-btn {
    display: inline-flex;
  }
}
</style>
