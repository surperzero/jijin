<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { getAdminQuotasApi, getAdminUsersApi, resetQuotaApi, updateQuotaApi, updateUserRoleApi, updateUserStatusApi } from '@/api/admin'

const users = ref<any[]>([])
const quotas = ref<any[]>([])

async function loadAdminData() {
  const [userRes, quotaRes] = await Promise.allSettled([
    getAdminUsersApi({ page: 1, size: 20 }),
    getAdminQuotasApi({ page: 1, size: 20 }),
  ])

  users.value = userRes.status === 'fulfilled' ? userRes.value.data?.records || [] : []
  quotas.value = quotaRes.status === 'fulfilled' ? quotaRes.value.data?.records || [] : []
}

async function toggleStatus(user: any) {
  const nextStatus = user.status === 1 ? 0 : 1
  await updateUserStatusApi(user.id, nextStatus)
  ElMessage.success('用户状态已更新')
  await loadAdminData()
}

async function toggleRole(user: any) {
  const nextRole = user.role === 1 ? 0 : 1
  await updateUserRoleApi(user.id, nextRole)
  ElMessage.success('用户角色已更新')
  await loadAdminData()
}

async function extendQuota(quota: any) {
  await updateQuotaApi(quota.userId, { totalQuota: Number(quota.totalQuota || 0) + 20 })
  ElMessage.success('额度已扩容')
  await loadAdminData()
}

async function resetQuota(quota: any) {
  await resetQuotaApi(quota.userId)
  ElMessage.success('额度已重置')
  await loadAdminData()
}

onMounted(loadAdminData)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          管理控制台
        </p>
        <h1 class="page-title">
          让运营控制更清晰，也更有分量。
        </h1>
        <p class="page-subtitle">
          管理动作不该像调试接口。这里把用户治理和 AI 额度管理整理成更容易判断的控制界面。
        </p>
      </div>
    </header>

    <section class="family-grid">
      <PanelSection
        title="用户治理"
        eyebrow="账号控制"
        subtitle="把角色与状态切换包装成明确的运营动作，而不是字段级别的硬编辑。"
      >
        <table
          v-if="users.length"
          class="data-table"
        >
          <thead>
            <tr><th>用户</th><th>状态</th><th>角色</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr
              v-for="user in users"
              :key="user.id"
            >
              <td>
                <strong>{{ user.nickname || user.username }}</strong>
                <div class="muted">
                  {{ user.username }}
                </div>
              </td>
              <td>{{ user.status === 1 ? '启用' : '禁用' }}</td>
              <td>{{ user.role === 1 ? '管理员' : '成员' }}</td>
              <td>
                <div class="button-row compact">
                  <button
                    class="btn secondary"
                    @click="toggleStatus(user)"
                  >
                    切换状态
                  </button>
                  <button
                    class="btn ghost"
                    @click="toggleRole(user)"
                  >
                    切换角色
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </PanelSection>

      <PanelSection
        title="AI 额度管理"
        eyebrow="资源控制"
        subtitle="把额度当作运营容量来管理，而不是隐藏的后台脚注。"
      >
        <table
          v-if="quotas.length"
          class="data-table"
        >
          <thead>
            <tr><th>用户 ID</th><th>总额度</th><th>已使用</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr
              v-for="quota in quotas"
              :key="quota.id"
            >
              <td>{{ quota.userId }}</td>
              <td>{{ quota.totalQuota }}</td>
              <td>{{ quota.usedQuota }}</td>
              <td>
                <div class="button-row compact">
                  <button
                    class="btn secondary"
                    @click="extendQuota(quota)"
                  >
                    增加 20
                  </button>
                  <button
                    class="btn ghost"
                    @click="resetQuota(quota)"
                  >
                    重置已用
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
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

.button-row.compact :deep(.btn),
.button-row.compact .btn {
  padding: 10px 12px;
}

@media (max-width: 1080px) {
  .family-grid {
    grid-template-columns: 1fr;
  }
}
</style>
