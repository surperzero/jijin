<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { getProfileApi, getSettingsApi, updateProfileApi, updateSettingsApi } from '@/api/user'

const profile = ref<any>({ nickname: '', email: '', gender: 0, avatar: '' })
const settings = ref<any>({ pushEnabled: 1, priceAlertEnabled: 1, copyTradeVisible: 1, theme: 'light', language: 'zh-CN' })

async function loadSettings() {
  const [profileRes, settingRes] = await Promise.allSettled([getProfileApi(), getSettingsApi()])
  profile.value = {
    ...profile.value,
    ...(profileRes.status === 'fulfilled' ? profileRes.value.data || {} : {}),
  }
  settings.value = {
    ...settings.value,
    ...(settingRes.status === 'fulfilled' ? settingRes.value.data || {} : {}),
  }
}

async function saveProfile() {
  await updateProfileApi(profile.value)
  ElMessage.success('个人资料已保存')
}

async function saveSettings() {
  await updateSettingsApi(settings.value)
  ElMessage.success('系统偏好已保存')
}

onMounted(loadSettings)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          系统设置
        </p>
        <h1 class="page-title">
          把设置页也做成产品的一部分，而不是补丁区。
        </h1>
        <p class="page-subtitle">
          把个人信息和系统偏好分开布局，但保持统一的视觉节奏，让页面更好读，也更可信。
        </p>
      </div>
    </header>

    <section class="family-grid">
      <PanelSection
        title="个人资料"
        eyebrow="身份信息"
        subtitle="管理你在系统中的展示身份和基础资料。"
      >
        <div class="form-grid">
          <div class="field">
            <label>昵称</label>
            <input v-model="profile.nickname">
          </div>
          <div class="field">
            <label>邮箱</label>
            <input v-model="profile.email">
          </div>
          <div class="field">
            <label>性别</label>
            <select v-model="profile.gender">
              <option :value="0">
                未透露
              </option>
              <option :value="1">
                男
              </option>
              <option :value="2">
                女
              </option>
            </select>
          </div>
          <div class="field">
            <label>头像地址</label>
            <input v-model="profile.avatar">
          </div>
        </div>
        <div class="button-row">
          <button
            class="btn primary"
            @click="saveProfile"
          >
            保存资料
          </button>
        </div>
      </PanelSection>

      <PanelSection
        title="系统偏好"
        eyebrow="行为设置"
        subtitle="按产品行为组织这些选项，而不是按数据库字段名堆叠。"
      >
        <div class="form-grid">
          <div class="field">
            <label>语言</label>
            <select v-model="settings.language">
              <option value="zh-CN">
                中文
              </option>
              <option value="en-US">
                English
              </option>
            </select>
          </div>
          <div class="field">
            <label>主题</label>
            <select v-model="settings.theme">
              <option value="light">
                浅色
              </option>
            </select>
          </div>
          <div class="field">
            <label>推送通知</label>
            <select v-model="settings.pushEnabled">
              <option :value="1">
                开启
              </option>
              <option :value="0">
                关闭
              </option>
            </select>
          </div>
          <div class="field">
            <label>价格提醒</label>
            <select v-model="settings.priceAlertEnabled">
              <option :value="1">
                开启
              </option>
              <option :value="0">
                关闭
              </option>
            </select>
          </div>
          <div class="field">
            <label>跟投可见性</label>
            <select v-model="settings.copyTradeVisible">
              <option :value="1">
                可见
              </option>
              <option :value="0">
                隐藏
              </option>
            </select>
          </div>
        </div>
        <div class="button-row">
          <button
            class="btn secondary"
            @click="saveSettings"
          >
            保存设置
          </button>
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.family-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

@media (max-width: 960px) {
  .family-grid {
    grid-template-columns: 1fr;
  }
}
</style>
