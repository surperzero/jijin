<template>
  <div>
    <el-page-header @back="$router.back()" title="AI管理" />
    <el-card style="margin-top:20px">
      <el-table :data="quotas" v-loading="loading" border size="small">
        <el-table-column prop="userId" label="用户ID" width="90" />
        <el-table-column label="总配额" width="140">
          <template #default="{ row }">
            <el-input-number
              v-model="row.totalQuota"
              :min="0"
              :precision="0"
              size="small"
              controls-position="right"
              @change="(val: number) => handleQuotaChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="usedQuota" label="已用" width="90" />
        <el-table-column label="剩余" width="90">
          <template #default="{ row }">
            {{ row.totalQuota - row.usedQuota }}
          </template>
        </el-table-column>
        <el-table-column prop="resetDate" label="重置日期" width="120" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-popconfirm title="确认重置已用配额为0？" @confirm="handleReset(row)">
              <template #reference>
                <el-button type="warning" size="small" link>重置</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-if="total > 0"
        style="margin-top:16px;justify-content:flex-end"
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="pageSize"
        v-model:current-page="currentPage"
        @current-change="loadQuotas"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminQuotasApi, updateQuotaApi, resetQuotaApi } from '@/api/admin'

const loading = ref(false)
const quotas = ref<any[]>([])
const currentPage = ref(1)
const pageSize = 20
const total = ref(0)

async function loadQuotas() {
  loading.value = true
  try {
    const res: any = await getAdminQuotasApi({ page: currentPage.value, size: pageSize })
    quotas.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function handleQuotaChange(row: any, val: number) {
  await updateQuotaApi(row.userId, { totalQuota: val })
  ElMessage.success('配额已更新')
}

async function handleReset(row: any) {
  await resetQuotaApi(row.userId)
  row.usedQuota = 0
  ElMessage.success('已重置')
}

onMounted(() => loadQuotas())
</script>
