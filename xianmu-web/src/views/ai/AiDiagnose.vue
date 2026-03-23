<template>
  <div>
    <h3 style="margin-bottom:16px">AI 投资诊断</h3>
    <el-card>
      <el-form inline>
        <el-form-item label="选择组合">
          <el-select v-model="selectedId" placeholder="选择投资组合" style="width:240px">
            <el-option v-for="p in portfolios" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleDiagnose" :loading="loading" :disabled="!selectedId">开始诊断</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card v-if="report" style="margin-top:20px">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>{{ report.title }}</span>
          <el-tag>评分: {{ report.score }}</el-tag>
        </div>
      </template>
      <div style="white-space:pre-wrap;line-height:1.8">{{ report.content }}</div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getPortfolioListApi } from '@/api/trade'
import { diagnosePortfolioApi } from '@/api/ai'

const portfolios = ref<any[]>([])
const selectedId = ref<number | null>(null)
const loading = ref(false)
const report = ref<any>(null)

onMounted(async () => {
  const res: any = await getPortfolioListApi()
  portfolios.value = res.data || []
})

async function handleDiagnose() {
  if (!selectedId.value) return
  loading.value = true
  try {
    const res: any = await diagnosePortfolioApi(selectedId.value)
    report.value = res.data
  } finally {
    loading.value = false
  }
}
</script>
