<template>
  <div>
    <el-page-header @back="$router.back()" title="创建投资目标" />
    <el-card style="margin-top:20px;max-width:600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="目标名称">
          <el-input v-model="form.name" placeholder="如：孩子教育基金" />
        </el-form-item>
        <el-form-item label="场景">
          <el-select v-model="form.scene" style="width:100%">
            <el-option :value="1" label="教育金" />
            <el-option :value="2" label="养老金" />
            <el-option :value="3" label="购房" />
            <el-option :value="4" label="旅行" />
            <el-option :value="5" label="自定义" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标金额">
          <el-input-number v-model="form.targetAmount" :min="1000" :step="10000" style="width:100%" />
        </el-form-item>
        <el-form-item label="截止日期">
          <el-date-picker v-model="form.deadline" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="风险偏好">
          <el-radio-group v-model="form.riskLevel">
            <el-radio :value="1">保守</el-radio>
            <el-radio :value="2">稳健</el-radio>
            <el-radio :value="3">积极</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleCreate" :loading="loading" style="width:100%">创建目标</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createGoalApi } from '@/api/goal'

const router = useRouter()
const loading = ref(false)
const form = reactive({ name: '', scene: 5, targetAmount: 100000, deadline: '', riskLevel: 2 })

async function handleCreate() {
  if (!form.name) { ElMessage.warning('请输入目标名称'); return }
  loading.value = true
  try {
    await createGoalApi(form)
    ElMessage.success('创建成功')
    router.push('/goal')
  } finally {
    loading.value = false
  }
}
</script>
