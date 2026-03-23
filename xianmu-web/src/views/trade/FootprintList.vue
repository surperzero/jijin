<template>
  <div>
    <h3 style="margin-bottom:16px">我的投资足迹</h3>
    <el-card>
      <el-table v-if="footprints.length" :data="footprints" stripe>
        <el-table-column prop="tradeDate" label="日期" width="120" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.actionType === 1" type="success">加仓</el-tag>
            <el-tag v-else type="danger">减仓</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.assetType === 1" size="small">基金</el-tag>
            <el-tag v-else size="small" type="warning">股票</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="代码" width="120" />
        <el-table-column prop="name" label="名称" />
        <el-table-column label="数量" width="120">
          <template #default="{ row }">{{ row.quantity }}</template>
        </el-table-column>
        <el-table-column label="金额" width="140">
          <template #default="{ row }">{{ (row.amount ?? 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="可见性" width="120">
          <template #default="{ row }">
            <el-switch
              :model-value="row.visibility === 0"
              active-text="公开"
              inactive-text="隐藏"
              @change="handleToggleVisibility(row)"
            />
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无投资足迹" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyFootprintsApi, toggleFootprintVisibilityApi } from '@/api/trade'

const footprints = ref<any[]>([])

onMounted(() => { loadFootprints() })

async function loadFootprints() {
  const res: any = await getMyFootprintsApi()
  footprints.value = res.data || []
}

async function handleToggleVisibility(row: any) {
  await toggleFootprintVisibilityApi(row.id)
  ElMessage.success('已切换可见性')
  loadFootprints()
}
</script>
