<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>我的投资目标</h3>
      <el-button type="primary" @click="$router.push('/goal/create')">创建目标</el-button>
    </div>
    <el-row :gutter="16">
      <el-col :span="8" v-for="g in goals" :key="g.id">
        <el-card shadow="hover" style="margin-bottom:16px;cursor:pointer" @click="$router.push(`/goal/${g.id}`)">
          <div style="display:flex;justify-content:space-between;margin-bottom:8px">
            <span style="font-weight:600">{{ g.name }}</span>
            <el-tag size="small" :type="g.status === 2 ? 'success' : g.status === 0 ? 'info' : ''">
              {{ g.status === 2 ? '已达成' : g.status === 0 ? '已放弃' : '进行中' }}
            </el-tag>
          </div>
          <el-progress :percentage="Math.min(100, Math.round((g.currentAmount / g.targetAmount) * 100))" />
          <div style="display:flex;justify-content:space-between;margin-top:8px;font-size:13px;color:#909399">
            <span>¥{{ g.currentAmount }} / ¥{{ g.targetAmount }}</span>
            <span v-if="g.deadline">截止 {{ g.deadline }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="!goals.length" description="暂无投资目标" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getGoalListApi } from '@/api/goal'

const goals = ref<any[]>([])

onMounted(async () => {
  const res: any = await getGoalListApi()
  goals.value = res.data || []
})
</script>
