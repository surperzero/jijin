<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import MetricCard from '@/components/data/MetricCard.vue'
import PanelSection from '@/components/data/PanelSection.vue'
import { getAiQuotaApi } from '@/api/ai'
import { getMyFamilyApi } from '@/api/family'
import { getGoalListApi } from '@/api/goal'
import { getNewsListApi } from '@/api/news'
import { getPostListApi } from '@/api/social'
import { getPortfolioListApi } from '@/api/trade'
import { formatCompact, formatCurrency, formatPercent } from '@/utils/format'

const loading = ref(true)
const portfolios = ref<any[]>([])
const goals = ref<any[]>([])
const news = ref<any[]>([])
const posts = ref<any[]>([])
const quota = ref<any | null>(null)
const family = ref<any | null>(null)

const totals = computed(() => {
  const totalAmount = portfolios.value.reduce((sum, item) => sum + Number(item.totalAmount || 0), 0)
  const totalProfit = portfolios.value.reduce((sum, item) => sum + Number(item.totalProfit || 0), 0)
  const averageRate = portfolios.value.length > 0 ? totalProfit / Math.max(totalAmount, 1) * 100 : 0

  return [
    { label: '受管资产', value: formatCurrency(totalAmount), tone: 'neutral' as const, hint: `已接入 ${portfolios.value.length} 个投资组合` },
    { label: '当前浮盈', value: formatCurrency(totalProfit), tone: totalProfit >= 0 ? 'good' as const : 'alert' as const, hint: `平均收益率 ${formatPercent(averageRate)}` },
    { label: '目标数量', value: formatCompact(goals.value.length), tone: goals.value.length > 0 ? 'good' as const : 'neutral' as const, hint: '目标体系已纳入看板' },
    { label: 'AI 剩余额度', value: quota.value ? `${Math.max((quota.value.totalQuota || 0) - (quota.value.usedQuota || 0), 0)}` : '--', tone: 'neutral' as const, hint: family.value ? `已关联 ${family.value.memberCount || 0} 位家庭成员` : '尚未建立家庭协作空间' },
  ]
})

async function loadOverview() {
  loading.value = true
  try {
    const [portfolioRes, goalRes, newsRes, postRes, quotaRes, familyRes] = await Promise.allSettled([
      getPortfolioListApi(),
      getGoalListApi(),
      getNewsListApi({ page: 1, size: 4 }),
      getPostListApi({ page: 1, size: 4 }),
      getAiQuotaApi(),
      getMyFamilyApi(),
    ])

    portfolios.value = portfolioRes.status === 'fulfilled' ? portfolioRes.value.data || [] : []
    goals.value = goalRes.status === 'fulfilled' ? goalRes.value.data || [] : []
    news.value = newsRes.status === 'fulfilled' ? newsRes.value.data?.records || [] : []
    posts.value = postRes.status === 'fulfilled' ? postRes.value.data?.records || [] : []
    quota.value = quotaRes.status === 'fulfilled' ? quotaRes.value.data : null
    family.value = familyRes.status === 'fulfilled' ? familyRes.value.data : null
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          总览视图
        </p>
        <h1 class="page-title">
          资产、判断与上下文，集中在一张屏里。
        </h1>
        <p class="page-subtitle">
          把组合健康度、家庭协同、AI 额度与市场信号放在同一个工作面里，减少来回跳转，提升决策节奏。
        </p>
      </div>
      <div class="button-row">
        <button
          class="btn secondary"
          @click="loadOverview"
        >
          刷新快照
        </button>
      </div>
    </header>

    <section class="stat-grid">
      <MetricCard
        v-for="item in totals"
        :key="item.label"
        :item="item"
      />
    </section>

    <section class="panel-grid overview-grid">
      <PanelSection
        title="重点组合"
        eyebrow="实时账本"
        subtitle="优先展示对当日判断最有影响的组合，减少低价值信息干扰。"
      >
        <table
          v-if="portfolios.length"
          class="data-table"
        >
          <thead>
            <tr>
              <th>Name</th>
              <th>总资产</th>
              <th>收益</th>
              <th>收益率</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="portfolio in portfolios.slice(0, 5)"
              :key="portfolio.id"
            >
              <td>
                <strong>{{ portfolio.name }}</strong>
                <div class="muted">
                  {{ portfolio.description || '暂无组合说明' }}
                </div>
              </td>
              <td>{{ formatCurrency(portfolio.totalAmount) }}</td>
              <td :class="Number(portfolio.totalProfit) >= 0 ? 'positive' : 'negative'">
                {{ formatCurrency(portfolio.totalProfit) }}
              </td>
              <td>{{ formatPercent(portfolio.profitRate) }}</td>
            </tr>
          </tbody>
        </table>
        <div
          v-else
          class="empty-state"
        >
          {{ loading ? '正在加载组合数据...' : '当前还没有创建任何投资组合。' }}
        </div>
      </PanelSection>

      <PanelSection
        title="目标体系"
        eyebrow="承诺事项"
        subtitle="目标不应该藏在二级页里，期限和金额必须跟当前资产一起看。"
      >
        <div
          v-if="goals.length"
          class="goal-stack"
        >
          <article
            v-for="goal in goals.slice(0, 4)"
            :key="goal.id"
            class="goal-card"
          >
            <div>
              <strong>{{ goal.name }}</strong>
              <p class="muted">
                目标金额 {{ formatCurrency(goal.targetAmount) }}
              </p>
            </div>
            <span class="chip good">场景 {{ goal.scene ?? '--' }}</span>
          </article>
        </div>
        <div
          v-else
          class="empty-state"
        >
          {{ loading ? '正在加载目标...' : '还没有目标，先定义方向，再谈优化路径。' }}
        </div>
      </PanelSection>

      <PanelSection
        title="市场叙事"
        eyebrow="资讯与社区"
        subtitle="把公开资讯和社区讨论并列展示，方便快速交叉阅读。"
      >
        <div class="stack-two">
          <div>
            <p class="panel-label">
              最新资讯
            </p>
            <div
              v-if="news.length"
              class="list-stack"
            >
              <article
                v-for="item in news.slice(0, 3)"
                :key="item.id"
                class="story-row"
              >
                <strong>{{ item.title }}</strong>
                <span class="muted">{{ item.source || '资讯源' }}</span>
              </article>
            </div>
            <div
              v-else
              class="empty-state compact"
            >
              暂无资讯数据。
            </div>
          </div>
          <div>
            <p class="panel-label">
              社区热度
            </p>
            <div
              v-if="posts.length"
              class="list-stack"
            >
              <article
                v-for="post in posts.slice(0, 3)"
                :key="post.id"
                class="story-row"
              >
                <strong>{{ post.content }}</strong>
                <span class="muted">{{ post.commentCount || 0 }} 条评论</span>
              </article>
            </div>
            <div
              v-else
              class="empty-state compact"
            >
              暂无社区动态。
            </div>
          </div>
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.overview-grid {
  grid-template-columns: 1.2fr 0.9fr;
}

.goal-stack,
.list-stack {
  display: grid;
  gap: 12px;
}

.goal-card,
.story-row {
  display: grid;
  gap: 6px;
  padding: 16px;
  border-radius: 18px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.56);
}

.goal-card {
  grid-template-columns: 1fr auto;
  align-items: center;
}

.stack-two {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.panel-label {
  margin-bottom: 10px;
  color: var(--muted);
  font-size: 13px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.empty-state.compact {
  padding: 18px;
}

@media (max-width: 1024px) {
  .overview-grid,
  .stack-two {
    grid-template-columns: 1fr;
  }
}
</style>
