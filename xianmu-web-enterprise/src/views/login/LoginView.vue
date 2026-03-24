<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { registerApi } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const form = ref({
  username: '',
  password: '',
  nickname: '',
  phone: '',
})

async function submit() {
  const username = form.value.username.trim()
  const password = form.value.password.trim()

  if (!username || !password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }

  loading.value = true
  try {
    if (mode.value === 'login') {
      await userStore.login(username, password)
      ElMessage.success('已进入新版指挥台')
      await router.push('/overview')
      return
    }

    await registerApi({
      username,
      password,
      nickname: form.value.nickname.trim() || undefined,
      phone: form.value.phone.trim() || undefined,
    })
    ElMessage.success('注册成功，请登录')
    mode.value = 'login'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-shell">
    <section class="login-hero">
      <p class="page-eyebrow">
        仙木重构版
      </p>
      <h1>把理财产品重做成真正可用的投资操作台。</h1>
      <p>
        新前端不再走通用后台模板路线，而是用更稳定的信息层级、更高的信息密度和更明确的操作语义，
        让总览、市场、家庭、AI 和资讯形成统一工作面。
      </p>
      <div class="hero-points">
        <span>组合与收益实时联动</span>
        <span>家庭与目标协同管理</span>
        <span>AI 诊断和问答同屏完成</span>
      </div>
    </section>

    <section class="login-card surface">
      <div class="mode-switch">
        <button
          class="switch-btn"
          :class="{ active: mode === 'login' }"
          @click="mode = 'login'"
        >
          登录
        </button>
        <button
          class="switch-btn"
          :class="{ active: mode === 'register' }"
          @click="mode = 'register'"
        >
          注册
        </button>
      </div>

      <div class="page">
        <div>
          <p class="page-eyebrow">
            安全访问
          </p>
          <h2 class="page-title">
            {{ mode === 'login' ? '进入投资指挥台' : '创建新的账户空间' }}
          </h2>
          <p class="page-subtitle">
            延续现有认证服务，但用更清晰、更像产品而不是接口测试页的方式完成登录和注册。
          </p>
        </div>

        <div class="form-grid">
          <div class="field">
            <label for="username">用户名</label>
            <input
              id="username"
              v-model="form.username"
              placeholder="请输入用户名"
            >
          </div>
          <div class="field">
            <label for="password">密码</label>
            <input
              id="password"
              v-model="form.password"
              type="password"
              placeholder="请输入登录密码"
            >
          </div>
          <div
            v-if="mode === 'register'"
            class="field"
          >
            <label for="nickname">昵称</label>
            <input
              id="nickname"
              v-model="form.nickname"
              placeholder="系统内展示名称"
            >
          </div>
          <div
            v-if="mode === 'register'"
            class="field"
          >
            <label for="phone">手机号</label>
            <input
              id="phone"
              v-model="form.phone"
              placeholder="可选，用于找回和联系"
            >
          </div>
        </div>

        <div class="button-row">
          <button
            class="btn primary"
            :disabled="loading"
            @click="submit"
          >
            {{ loading ? '处理中...' : mode === 'login' ? '立即登录' : '创建账户' }}
          </button>
          <button
            class="btn ghost"
            @click="mode = mode === 'login' ? 'register' : 'login'"
          >
            {{ mode === 'login' ? '还没有账号？' : '已有账号，去登录' }}
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 520px);
  gap: 24px;
  padding: 28px;
}

.login-hero,
.login-card {
  padding: 32px;
}

.login-hero {
  display: grid;
  align-content: end;
  gap: 22px;
  border-radius: 32px;
  color: #fffaf3;
  background:
    linear-gradient(180deg, rgba(205, 163, 73, 0.22), transparent 35%),
    linear-gradient(135deg, #0f1720 0%, #172534 48%, #203747 100%);
  box-shadow: var(--shadow-strong);
}

.login-hero h1 {
  color: #fffaf3;
  font-size: clamp(2.8rem, 5vw, 5.4rem);
  line-height: 0.93;
}

.login-hero p:not(.page-eyebrow) {
  max-width: 620px;
  color: rgba(255, 245, 239, 0.8);
  line-height: 1.8;
  font-size: 1.05rem;
}

.hero-points {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.hero-points span {
  padding: 12px 16px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.mode-switch {
  display: inline-grid;
  grid-template-columns: repeat(2, 1fr);
  padding: 6px;
  border-radius: 999px;
  background: rgba(24, 35, 48, 0.08);
  margin-bottom: 26px;
}

.switch-btn {
  border: 0;
  background: transparent;
  padding: 12px 16px;
  border-radius: 999px;
  color: var(--muted);
  font-weight: 700;
}

.switch-btn.active {
  color: #fffaf2;
  background: linear-gradient(135deg, #c34f1c, #de6c3e);
}

@media (max-width: 960px) {
  .login-shell {
    grid-template-columns: 1fr;
    padding: 16px;
  }

  .login-hero,
  .login-card {
    padding: 24px;
  }
}
</style>
