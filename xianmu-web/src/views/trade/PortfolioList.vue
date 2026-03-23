<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>我的投资组合</h3>
      <el-button type="primary" @click="showCreate = true">创建组合</el-button>
    </div>
    <el-row :gutter="16">
      <el-col :span="8" v-for="p in list" :key="p.id">
        <el-card shadow="hover" style="margin-bottom:16px;cursor:pointer" @click="$router.push(`/portfolio/${p.id}`)">
          <div style="font-weight:600;margin-bottom:8px">{{ p.name }}</div>
          <div style="font-size:22px;font-weight:bold;margin-bottom:4px">¥{{ formatMoney(p.totalAmount) }}</div>
          <div :class="p.profitRate >= 0 ? 'rise' : 'fall'">收益率 {{ formatPercent(p.profitRate) }}</div>
          <div style="color:#909399;font-size:12px;margin-top:8px">{{ p.description || '暂无描述' }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="!list.length" description="暂无组合" />

    <el-dialog v-model="showCreate" title="创建投资组合" width="400px">
      <el-form :model="form">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio :value="1">基金组合</el-radio>
            <el-radio :value="2">股票组合</el-radio>
            <el-radio :value="3">自持基金</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" /></el-form-item>
        <el-form-item label="初始资金" v-if="form.type !== 3"><el-input-number v-model="form.initialAmount" :min="0" :step="10000" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getPortfolioListApi, createPortfolioApi } from '@/api/trade'
import { formatMoney, formatPercent } from '@/utils/format'

const list = ref<any[]>([])
const showCreate = ref(false)
const form = reactive({ name: '', description: '', type: 1, initialAmount: 100000 })

async function load() {
  const res: any = await getPortfolioListApi()
  list.value = res.data || []
}

async function handleCreate() {
  await createPortfolioApi(form)
  ElMessage.success('创建成功')
  showCreate.value = false
  form.name = ''; form.description = ''; form.type = 1; form.initialAmount = 100000
  load()
}

onMounted(load)
</script>
