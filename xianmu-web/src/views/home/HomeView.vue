<template>
  <div class="home">
    <el-row :gutter="20">
      <el-col :span="16">
        <el-card shadow="hover" class="mb-20">
          <template #header>
            <span>我的组合概览</span>
          </template>
          <el-empty v-if="!portfolios.length" description="暂无投资组合">
            <el-button type="primary" @click="$router.push('/portfolio')">创建组合</el-button>
          </el-empty>
          <div v-else class="portfolio-grid">
            <div v-for="p in portfolios" :key="p.id" class="portfolio-item" @click="$router.push(`/portfolio/${p.id}`)">
              <div class="name">{{ p.name }}</div>
              <div class="amount">¥{{ formatMoney(p.totalAmount) }}</div>
              <div :class="p.profitRate >= 0 ? 'rise' : 'fall'">
                {{ formatPercent(p.profitRate) }}
              </div>
            </div>
          </div>
        </el-card>

        <el-card shadow="hover">
          <template #header>
            <span>快讯</span>
          </template>
          <div v-if="flashNews.length" class="flash-list">
            <div v-for="n in flashNews.slice(0, 10)" :key="n.id" class="flash-item">
              <span class="time">{{ n.publishTime?.substring(11, 16) }}</span>
              <span class="content">{{ n.content }}</span>
            </div>
          </div>
          <el-empty v-else description="暂无快讯" />
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="hover" class="mb-20">
          <template #header>
            <span>快捷操作</span>
          </template>
          <div class="quick-actions">
            <el-button @click="$router.push('/market')">查看行情</el-button>
            <el-button @click="$router.push('/trade/order')">模拟交易</el-button>
            <el-button @click="$router.push('/ai/chat')">AI对话</el-button>
            <el-button @click="$router.push('/goal/create')">创建目标</el-button>
          </div>
        </el-card>

        <el-card shadow="hover">
          <template #header>
            <span>AI额度</span>
          </template>
          <div v-if="quota" class="quota-info">
            <el-progress :percentage="Math.round((quota.usedQuota / quota.totalQuota) * 100)" :color="'#3b82f6'" />
            <p>已使用 {{ quota.usedQuota }} / {{ quota.totalQuota }} 次</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getPortfolioListApi } from '@/api/trade'
import { getFlashNewsApi } from '@/api/news'
import { getAiQuotaApi } from '@/api/ai'
import { formatMoney, formatPercent } from '@/utils/format'

const portfolios = ref<any[]>([])
const flashNews = ref<any[]>([])
const quota = ref<any>(null)

onMounted(async () => {
  try {
    const [pRes, nRes, qRes]: any[] = await Promise.allSettled([
      getPortfolioListApi(),
      getFlashNewsApi(),
      getAiQuotaApi(),
    ])
    if (pRes.status === 'fulfilled') portfolios.value = pRes.value?.data || []
    if (nRes.status === 'fulfilled') flashNews.value = nRes.value?.data || []
    if (qRes.status === 'fulfilled') quota.value = qRes.value?.data
  } catch {}
})
</script>

<style scoped lang="scss">
.mb-20 { margin-bottom: 20px; }
.portfolio-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}
.portfolio-item {
  padding: 16px;
  border: 1px solid var(--xm-border);
  border-radius: var(--xm-radius-sm);
  cursor: pointer;
  transition: all 0.3s;
  background: var(--xm-bg-card);
  &:hover {
    box-shadow: var(--xm-shadow-md);
    border-color: var(--xm-primary-light);
    transform: translateY(-2px);
  }
  .name { font-weight: 500; margin-bottom: 8px; color: var(--xm-text); }
  .amount { font-size: 20px; font-weight: bold; margin-bottom: 4px; color: var(--xm-text); }
}
.flash-list {
  max-height: 300px;
  overflow-y: auto;
}
.flash-item {
  padding: 8px 0;
  border-bottom: 1px solid var(--xm-border-light);
  .time { color: var(--xm-text-muted); margin-right: 12px; font-size: 13px; }
  .content { font-size: 14px; color: var(--xm-text); }
}
.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.quota-info {
  text-align: center;
  p { margin-top: 8px; color: var(--xm-text-secondary); font-size: 13px; }
}
</style>
