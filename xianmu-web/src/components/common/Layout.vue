<template>
  <el-container class="layout">
    <el-aside :width="appStore.sidebarCollapsed ? '64px' : '220px'" class="sidebar">
      <div class="logo">
        <div class="logo-icon">牧</div>
        <span v-if="!appStore.sidebarCollapsed" class="logo-text">闲牧</span>
      </div>
      <el-menu
        :default-active="route.path"
        :collapse="appStore.sidebarCollapsed"
        router
        background-color="transparent"
        text-color="rgba(255,255,255,0.65)"
        active-text-color="#60a5fa"
      >
        <el-menu-item index="/">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页</template>
        </el-menu-item>
        <el-menu-item index="/market">
          <el-icon><TrendCharts /></el-icon>
          <template #title>行情</template>
        </el-menu-item>
        <el-menu-item index="/portfolio">
          <el-icon><Wallet /></el-icon>
          <template #title>组合</template>
        </el-menu-item>
        <el-menu-item index="/watchlist">
          <el-icon><Star /></el-icon>
          <template #title>自选</template>
        </el-menu-item>
        <el-menu-item index="/social">
          <el-icon><ChatDotRound /></el-icon>
          <template #title>社区</template>
        </el-menu-item>
        <el-menu-item index="/ai">
          <el-icon><MagicStick /></el-icon>
          <template #title>AI诊断</template>
        </el-menu-item>
        <el-menu-item index="/goal">
          <el-icon><Flag /></el-icon>
          <template #title>目标投资</template>
        </el-menu-item>
        <el-menu-item index="/family">
          <el-icon><House /></el-icon>
          <template #title>家庭空间</template>
        </el-menu-item>
        <el-menu-item index="/news">
          <el-icon><Notebook /></el-icon>
          <template #title>资讯</template>
        </el-menu-item>
        <el-menu-item index="/settings">
          <el-icon><Setting /></el-icon>
          <template #title>设置</template>
        </el-menu-item>
        <template v-if="userStore.isAdmin">
          <el-menu-item-group title="管理后台">
            <el-menu-item index="/admin/users">
              <el-icon><User /></el-icon>
              <template #title>用户管理</template>
            </el-menu-item>
            <el-menu-item index="/admin/ai">
              <el-icon><Cpu /></el-icon>
              <template #title>AI管理</template>
            </el-menu-item>
          </el-menu-item-group>
        </template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="appStore.toggleSidebar">
            <Fold v-if="!appStore.sidebarCollapsed" />
            <Expand v-else />
          </el-icon>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="28" class="user-avatar">{{ (userStore.userInfo?.nickname || userStore.userInfo?.username || '用')[0] }}</el-avatar>
              {{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="settings">个人设置</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import {
  HomeFilled, TrendCharts, Wallet, Star, ChatDotRound,
  MagicStick, Flag, House, Notebook, Setting,
  Fold, Expand, ArrowDown, User, Cpu
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()

function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    userStore.logout().then(() => router.push('/login'))
  } else if (cmd === 'settings') {
    router.push('/settings')
  }
}
</script>

<style scoped lang="scss">
.layout {
  height: 100vh;
}
.sidebar {
  background: var(--xm-bg-sidebar);
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
  position: relative;

  &::after {
    content: '';
    position: absolute;
    top: 0;
    right: 0;
    width: 1px;
    height: 100%;
    background: linear-gradient(180deg, rgba(59,130,246,0.3) 0%, rgba(59,130,246,0.05) 100%);
  }

  .logo {
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    background: rgba(0, 0, 0, 0.15);
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  }
  .logo-icon {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    background: linear-gradient(135deg, #3b82f6, #60a5fa);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 16px;
    font-weight: bold;
    box-shadow: 0 0 12px rgba(59, 130, 246, 0.4);
  }
  .logo-text {
    color: #fff;
    font-size: 18px;
    font-weight: 600;
    letter-spacing: 2px;
  }

  .el-menu {
    border-right: none;
  }

  :deep(.el-menu-item) {
    margin: 2px 8px;
    border-radius: 8px;
    transition: all 0.25s;
    &:hover {
      background: rgba(59, 130, 246, 0.12) !important;
    }
    &.is-active {
      background: rgba(59, 130, 246, 0.18) !important;
      box-shadow: 0 0 12px rgba(59, 130, 246, 0.15);
    }
  }
  :deep(.el-menu-item-group__title) {
    color: rgba(255, 255, 255, 0.35);
    padding-left: 24px;
    font-size: 12px;
  }
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--xm-bg-header);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--xm-border);
  box-shadow: var(--xm-shadow);
  z-index: 10;

  .collapse-btn {
    font-size: 20px;
    cursor: pointer;
    color: var(--xm-text-secondary);
    transition: color 0.2s;
    &:hover { color: var(--xm-primary); }
  }
  .user-info {
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--xm-text);
    font-size: 14px;
  }
  .user-avatar {
    background: linear-gradient(135deg, #3b82f6, #60a5fa);
    color: #fff;
    font-size: 13px;
  }
}
.main {
  background: var(--xm-bg);
}
</style>
