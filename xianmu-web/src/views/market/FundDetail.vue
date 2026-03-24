<template>
  <div class="fund-detail" v-loading="loading">
    <el-page-header @back="$router.back()" :title="fund?.fundName || '基金详情'">
      <template #extra>
        <el-button :icon="isWatched ? StarFilled : Star" :type="isWatched ? 'warning' : 'default'" circle @click="toggleWatch" :loading="watchLoading" />
      </template>
    </el-page-header>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="16">
        <el-card>
          <div class="nav-info" v-if="fund">
            <span class="nav-value">{{ fund.nav }}</span>
            <span :class="fund.dayGrowth != null ? (fund.dayGrowth >= 0 ? 'rise' : 'fall') : ''">{{ formatPercent(fund.dayGrowth) }}</span>
          </div>
          <el-radio-group v-model="period" size="small" style="margin-bottom:12px" @change="handlePeriodChange">
            <el-radio-button value="week">周线</el-radio-button>
            <el-radio-button value="month">月线</el-radio-button>
            <el-radio-button value="year">年线</el-radio-button>
            <el-radio-button v-if="fundAge >= 3" value="threeYear">近三年</el-radio-button>
            <el-radio-button v-if="fundAge >= 10" value="tenYear">近十年</el-radio-button>
            <el-radio-button value="all">成立以来</el-radio-button>
          </el-radio-group>
          <div ref="chartRef" style="height:400px"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card v-if="fund">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="代码">{{ fund.fundCode }}</el-descriptions-item>
            <el-descriptions-item label="类型">{{ fund.fundType }}</el-descriptions-item>
            <el-descriptions-item label="公司">{{ fund.company }}</el-descriptions-item>
            <el-descriptions-item label="经理">{{ fund.manager }}</el-descriptions-item>
            <el-descriptions-item label="规模(亿)">{{ fund.fundSize }}</el-descriptions-item>
            <el-descriptions-item label="成立日期">{{ fund.establishDate }}</el-descriptions-item>
            <el-descriptions-item label="净值日期">{{ fund.navDate }}</el-descriptions-item>
            <el-descriptions-item label="最新净值">{{ fund.nav }}</el-descriptions-item>
            <el-descriptions-item label="近一周">
              <span :class="fund.weekGrowth != null ? (fund.weekGrowth >= 0 ? 'rise' : 'fall') : ''">{{ formatPercent(fund.weekGrowth) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="近一月">
              <span :class="fund.monthGrowth != null ? (fund.monthGrowth >= 0 ? 'rise' : 'fall') : ''">{{ formatPercent(fund.monthGrowth) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="近一年">
              <span :class="fund.yearGrowth != null ? (fund.yearGrowth >= 0 ? 'rise' : 'fall') : ''">{{ formatPercent(fund.yearGrowth) }}</span>
            </el-descriptions-item>
          </el-descriptions>
          <div style="display:flex;gap:8px;margin-top:16px">
            <el-button type="danger" style="flex:1" @click="router.push({ path: '/trade/fund', query: { code: fund.fundCode, name: fund.fundName, nav: fund.nav, direction: '1' } })">
              加仓
            </el-button>
            <el-button type="success" style="flex:1" @click="router.push({ path: '/trade/fund', query: { code: fund.fundCode, name: fund.fundName, nav: fund.nav, direction: '2' } })">
              减仓
            </el-button>
            <el-button type="warning" style="flex:1" @click="router.push({ path: '/trade/fund', query: { code: fund.fundCode, name: fund.fundName, nav: fund.nav, direction: '3' } })">
              定投
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { use, init, type EChartsType } from 'echarts/core'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getFundDetailApi, getFundNavApi } from '@/api/market'
import { checkWatchlistApi, addWatchlistStockApi, removeWatchlistStockApi, getWatchlistGroupsApi, getWatchlistStocksApi } from '@/api/trade'
import { formatPercent } from '@/utils/format'

use([LineChart, GridComponent, TooltipComponent, CanvasRenderer])

const route = useRoute()
const router = useRouter()
const code = route.params.code as string
const loading = ref(false)
const fund = ref<any>(null)
const chartRef = ref<HTMLElement>()
const period = ref('month')

// 自选状态
const isWatched = ref(false)
const watchLoading = ref(false)
const watchStockId = ref<number | null>(null)

async function checkWatch() {
  try {
    const res: any = await checkWatchlistApi(code)
    isWatched.value = res.data === true
    if (isWatched.value) {
      // 找到对应的 stockId 以便删除
      const stocksRes: any = await getWatchlistStocksApi()
      const found = (stocksRes.data?.stocks || []).find((s: any) => s.code === code)
      watchStockId.value = found?.id ?? null
    }
  } catch {
    isWatched.value = false
    watchStockId.value = null
  }
}

async function toggleWatch() {
  watchLoading.value = true
  try {
    if (isWatched.value && watchStockId.value) {
      await removeWatchlistStockApi(watchStockId.value)
      isWatched.value = false
      watchStockId.value = null
      ElMessage.success('已取消自选')
    } else {
      // 添加到第一个分组
      const groupRes: any = await getWatchlistGroupsApi()
      const groups = groupRes.data || []
      if (!groups.length) {
        ElMessage.warning('请先在自选页创建一个分组')
        return
      }
      const res: any = await addWatchlistStockApi({ groupId: groups[0].id, code, name: fund.value?.fundName || '', type: 1 })
      isWatched.value = true
      watchStockId.value = res.data?.id ?? null
      ElMessage.success('已添加自选')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '操作失败')
  } finally {
    watchLoading.value = false
  }
}

// 计算基金成立年限（用于判断是否显示近三年/近十年）
const fundAge = computed(() => {
  if (!fund.value?.establishDate) return 0
  const est = new Date(fund.value.establishDate)
  const now = new Date()
  return (now.getTime() - est.getTime()) / (365.25 * 24 * 60 * 60 * 1000)
})

// 每个周期对应的天数（交易日）
const periodDaysMap: Record<string, number> = {
  week: 5,          // 1周约5个交易日
  month: 22,        // 1月约22个交易日
  year: 250,        // 1年约250个交易日
  threeYear: 750,   // 3年约750个交易日
  tenYear: 2500,    // 10年约2500个交易日
  all: 3650,        // 成立以来（最多10年，避免首次加载过慢）
}

let chart: EChartsType | null = null

async function loadChart(mode: string) {
  loading.value = true
  try {
    const limit = periodDaysMap[mode] || 22
    const navRes: any = await getFundNavApi(code, limit)
    const navs = (navRes.data || []).reverse()
    if (!chartRef.value) return
    if (!chart) {
      chart = init(chartRef.value)
    }
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: navs.map((n: any) => n.navDate) },
      yAxis: { type: 'value', scale: true },
      series: [{
        type: 'line',
        data: navs.map((n: any) => n.nav),
        smooth: true,
        areaStyle: { opacity: 0.1 },
      }],
    })
  } finally {
    loading.value = false
  }
}

function handlePeriodChange(val: string) {
  loadChart(val)
}

onMounted(async () => {
  loading.value = true
  try {
    const detailRes: any = await getFundDetailApi(code)
    fund.value = detailRes.data
    await loadChart(period.value)
    checkWatch()
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.nav-info { margin-bottom: 16px; }
.nav-value { font-size: 28px; font-weight: bold; margin-right: 12px; }
</style>
