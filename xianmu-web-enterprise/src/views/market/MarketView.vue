<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { getFundListApi, getStockListApi, searchMarketApi } from '@/api/market'
import { formatCurrency, formatPercent } from '@/utils/format'

const keyword = ref('')
const mode = ref<'stocks' | 'funds' | 'search'>('stocks')
const stocks = ref<any[]>([])
const funds = ref<any[]>([])
const searchResult = ref<{ stocks: any[]; funds: any[] }>({ stocks: [], funds: [] })
const loading = ref(false)

async function loadDefaults() {
  loading.value = true
  try {
    const [stockRes, fundRes] = await Promise.all([
      getStockListApi({ page: 1, size: 8 }),
      getFundListApi({ page: 1, size: 8 }),
    ])

    stocks.value = stockRes.data?.records || []
    funds.value = fundRes.data?.records || []
  } catch {
    stocks.value = []
    funds.value = []
  } finally {
    loading.value = false
  }
}

async function runSearch() {
  if (!keyword.value.trim()) {
    mode.value = 'stocks'
    searchResult.value = { stocks: [], funds: [] }
    ElMessage.warning('请输入检索关键词')
    return
  }

  loading.value = true
  try {
    const result = await searchMarketApi(keyword.value.trim())
    searchResult.value = {
      stocks: result.data?.stocks || [],
      funds: result.data?.funds || [],
    }
    mode.value = 'search'
  } catch {
    searchResult.value = { stocks: [], funds: [] }
    mode.value = 'search'
  } finally {
    loading.value = false
  }
}

onMounted(loadDefaults)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          市场雷达
        </p>
        <h1 class="page-title">
          在调仓之前，先把市场看清楚。
        </h1>
        <p class="page-subtitle">
          搜索、列表和快速筛选放在同一视图里，不再为了看一个标的来回切多个页面。
        </p>
      </div>
    </header>

    <PanelSection
      title="市场检索"
      eyebrow="跨资产查询"
      subtitle="基金和股票共用一套检索入口，让操作从意图出发，而不是先猜应该点哪个标签。"
    >
      <div class="button-row">
        <div class="search-box">
          <input
            v-model="keyword"
            placeholder="输入代码、简称或名称"
            @keyup.enter="runSearch"
          >
        </div>
        <button
          class="btn primary"
          @click="runSearch"
        >
          开始检索
        </button>
        <button
          class="btn secondary"
          @click="mode = 'stocks'"
        >
          股票
        </button>
        <button
          class="btn secondary"
          @click="mode = 'funds'"
        >
          基金
        </button>
      </div>
    </PanelSection>

    <section class="panel-grid market-grid">
      <PanelSection
        v-if="mode !== 'funds'"
        title="股票看板"
        eyebrow="股票市场"
        subtitle="把价格、涨跌和基础识别信息压缩到一张表里，适合快速扫盘。"
      >
        <table
          v-if="(mode === 'search' ? searchResult.stocks : stocks).length"
          class="data-table"
        >
          <thead>
            <tr>
              <th>Name</th>
              <th>价格</th>
              <th>涨跌幅</th>
              <th>市值</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="stock in (mode === 'search' ? searchResult.stocks : stocks)"
              :key="stock.code"
            >
              <td>
                <strong>{{ stock.name }}</strong>
                <div class="muted">
                  {{ stock.code }}
                </div>
              </td>
              <td>{{ formatCurrency(stock.currentPrice) }}</td>
              <td :class="Number(stock.changePct) >= 0 ? 'positive' : 'negative'">
                {{ formatPercent(stock.changePct) }}
              </td>
              <td>{{ stock.marketCap || '--' }}</td>
            </tr>
          </tbody>
        </table>
        <div
          v-else
          class="empty-state"
        >
          {{ loading ? '正在查询股票...' : '未找到匹配的股票。' }}
        </div>
      </PanelSection>

      <PanelSection
        v-if="mode !== 'stocks'"
        title="基金看板"
        eyebrow="基金市场"
        subtitle="延续与股票一致的阅读节奏，净值和日涨跌不再散落在不同区域。"
      >
        <table
          v-if="(mode === 'search' ? searchResult.funds : funds).length"
          class="data-table"
        >
          <thead>
            <tr>
              <th>Name</th>
              <th>净值</th>
              <th>日涨跌</th>
              <th>类型</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="fund in (mode === 'search' ? searchResult.funds : funds)"
              :key="fund.code"
            >
              <td>
                <strong>{{ fund.name }}</strong>
                <div class="muted">
                  {{ fund.code }}
                </div>
              </td>
              <td>{{ Number(fund.nav || 0).toFixed(4) }}</td>
              <td :class="Number(fund.dayGrowth) >= 0 ? 'positive' : 'negative'">
                {{ formatPercent(fund.dayGrowth) }}
              </td>
              <td>{{ fund.type || '未分类' }}</td>
            </tr>
          </tbody>
        </table>
        <div
          v-else
          class="empty-state"
        >
          {{ loading ? '正在查询基金...' : '未找到匹配的基金。' }}
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.search-box {
  flex: 1;
  min-width: min(100%, 320px);
}

.search-box input {
  width: 100%;
  border: 1px solid rgba(24, 35, 48, 0.14);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.88);
  padding: 16px 18px;
}

.market-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

@media (max-width: 1024px) {
  .market-grid {
    grid-template-columns: 1fr;
  }
}
</style>
