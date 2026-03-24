<template>
  <div class="stock-detail" v-loading="loading">
    <el-page-header @back="$router.back()" :title="stock?.stockName || '股票详情'">
      <template #extra>
        <el-button :icon="isWatched ? StarFilled : Star" :type="isWatched ? 'warning' : 'default'" circle @click="toggleWatch" :loading="watchLoading" />
      </template>
    </el-page-header>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="16">
        <el-card>
          <div class="price-info" v-if="stock">
            <span class="price" :class="stock.changePct >= 0 ? 'rise' : 'fall'">{{ stock.currentPrice }}</span>
            <span :class="stock.changePct >= 0 ? 'rise' : 'fall'">{{ formatPercent(stock.changePct) }}</span>
          </div>
          <el-radio-group v-model="chartMode" size="small" @change="onChartModeChange" style="margin-bottom:12px">
            <el-radio-button value="trends">分时</el-radio-button>
            <el-radio-button value="101">日线</el-radio-button>
            <el-radio-button value="102">周线</el-radio-button>
            <el-radio-button value="103">月线</el-radio-button>
          </el-radio-group>
          <div ref="chartRef" style="height:500px"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card v-if="stock">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="代码">{{ stock.stockCode }}</el-descriptions-item>
            <el-descriptions-item label="市场">{{ stock.market }}</el-descriptions-item>
            <el-descriptions-item label="板块">{{ stock.sector }}</el-descriptions-item>
            <el-descriptions-item label="行业">{{ stock.industry }}</el-descriptions-item>
            <el-descriptions-item label="市盈率">{{ stock.peRatio }}</el-descriptions-item>
            <el-descriptions-item label="市净率">{{ stock.pbRatio }}</el-descriptions-item>
            <el-descriptions-item label="市值(亿)">{{ stock.marketCap }}</el-descriptions-item>
          </el-descriptions>
          <div style="display:flex;gap:8px;margin-top:16px">
            <el-button type="danger" style="flex:1" @click="router.push({ path: '/trade/stock', query: { code: stock.stockCode, name: stock.stockName, price: stock.currentPrice, direction: '1' } })">
              买入
            </el-button>
            <el-button type="success" style="flex:1" @click="router.push({ path: '/trade/stock', query: { code: stock.stockCode, name: stock.stockName, price: stock.currentPrice, direction: '2' } })">
              卖出
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { use, init, type EChartsType } from 'echarts/core'
import { LineChart, BarChart, CandlestickChart } from 'echarts/charts'
import {
  AxisPointerComponent,
  DataZoomComponent,
  GridComponent,
  LegendComponent,
  TooltipComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getStockDetailApi, getStockKlineApi, getStockTrendsApi } from '@/api/market'
import { checkWatchlistApi, addWatchlistStockApi, removeWatchlistStockApi, getWatchlistGroupsApi, getWatchlistStocksApi } from '@/api/trade'
import { formatPercent } from '@/utils/format'

use([
  LineChart,
  BarChart,
  CandlestickChart,
  AxisPointerComponent,
  DataZoomComponent,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  CanvasRenderer,
])

const route = useRoute()
const router = useRouter()
const code = route.params.code as string
const loading = ref(false)
const stock = ref<any>(null)
const chartRef = ref<HTMLElement>()
const chartMode = ref('101')
const chartInstance = shallowRef<EChartsType>()

// 自选状态
const isWatched = ref(false)
const watchLoading = ref(false)
const watchStockId = ref<number | null>(null)

async function checkWatch() {
  try {
    const res: any = await checkWatchlistApi(code)
    isWatched.value = res.data === true
    if (isWatched.value) {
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
      const groupRes: any = await getWatchlistGroupsApi()
      const groups = groupRes.data || []
      if (!groups.length) {
        ElMessage.warning('请先在自选页创建一个分组')
        return
      }
      const res: any = await addWatchlistStockApi({ groupId: groups[0].id, code, name: stock.value?.stockName || '', type: 2 })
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

function buildTrendsOption(trends: any[], preClose: number) {
  const times = trends.map(t => t.time)
  const prices = trends.map(t => t.price)
  const avgPrices = trends.map(t => t.avgPrice)
  const volumes = trends.map(t => t.volume || 0)

  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
    legend: {
      data: ['现价', '均价', '昨收'],
      top: 8,
    },
    grid: [
      { left: 60, right: 20, top: 40, height: '60%' },
      { left: 60, right: 20, top: '76%', height: '16%' },
    ],
    xAxis: [
      { type: 'category', data: times, gridIndex: 0, axisLabel: { show: false } },
      { type: 'category', data: times, gridIndex: 1 },
    ],
    yAxis: [
      { type: 'value', scale: true, gridIndex: 0, splitNumber: 4 },
      { type: 'value', gridIndex: 1, splitNumber: 2, axisLabel: { formatter: (v: number) => (v / 10000).toFixed(0) + '万' } },
    ],
    dataZoom: [
      { type: 'inside', xAxisIndex: [0, 1], start: 0, end: 100 },
      { type: 'slider', xAxisIndex: [0, 1], bottom: 0, height: 20, start: 0, end: 100 },
    ],
    series: [
      { name: '现价', type: 'line', data: prices, xAxisIndex: 0, yAxisIndex: 0, smooth: true, symbol: 'none', lineStyle: { color: '#1890ff' }, itemStyle: { color: '#1890ff' } },
      { name: '均价', type: 'line', data: avgPrices, xAxisIndex: 0, yAxisIndex: 0, smooth: true, symbol: 'none', lineStyle: { color: '#faad14', type: 'dashed' }, itemStyle: { color: '#faad14' } },
      { name: '昨收', type: 'line', data: Array(times.length).fill(preClose), xAxisIndex: 0, yAxisIndex: 0, symbol: 'none', lineStyle: { color: '#999', type: 'dotted' }, itemStyle: { color: '#999' } },
      { name: '成交量', type: 'bar', data: volumes, xAxisIndex: 1, yAxisIndex: 1, itemStyle: { color: '#1890ff' } },
    ],
  }
}

function buildChartOption(klines: any[]) {
  const dates = klines.map(k => k.tradeDate)
  const ohlc = klines.map(k => [k.openPrice, k.closePrice, k.lowPrice, k.highPrice])
  const volumes = klines.map(k => k.volume || 0)
  const volColors = klines.map(k => (k.closePrice >= k.openPrice ? '#ef5350' : '#26a69a'))
  const start = klines.length < 30 ? 0 : 50

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' },
      formatter(params: any[]) {
        const k = params.find((p: any) => p.seriesType === 'candlestick')
        if (!k) return ''
        const d = k.data
        const vol = params.find((p: any) => p.seriesType === 'bar')
        return `${k.axisValue}<br/>
          开盘: ${d[1]}<br/>收盘: ${d[2]}<br/>
          最低: ${d[3]}<br/>最高: ${d[4]}<br/>
          成交量: ${vol ? (vol.data / 10000).toFixed(0) + '万' : '-'}`
      },
    },
    axisPointer: { link: [{ xAxisIndex: 'all' }] },
    grid: [
      { left: 60, right: 20, top: 20, height: '60%' },
      { left: 60, right: 20, top: '76%', height: '16%' },
    ],
    xAxis: [
      { type: 'category', data: dates, gridIndex: 0, axisLabel: { show: false }, axisTick: { show: false } },
      { type: 'category', data: dates, gridIndex: 1 },
    ],
    yAxis: [
      { type: 'value', scale: true, gridIndex: 0, splitNumber: 4 },
      { type: 'value', scale: true, gridIndex: 1, splitNumber: 2, axisLabel: { formatter: (v: number) => (v / 10000).toFixed(0) + '万' } },
    ],
    dataZoom: [
      { type: 'inside', xAxisIndex: [0, 1], start, end: 100 },
      { type: 'slider', xAxisIndex: [0, 1], bottom: 0, height: 20, start, end: 100 },
    ],
    series: [
      {
        type: 'candlestick',
        data: ohlc,
        xAxisIndex: 0,
        yAxisIndex: 0,
        itemStyle: {
          color: '#ef5350',
          color0: '#26a69a',
          borderColor: '#ef5350',
          borderColor0: '#26a69a',
        },
      },
      {
        type: 'bar',
        data: volumes,
        xAxisIndex: 1,
        yAxisIndex: 1,
        itemStyle: {
          color: (params: any) => volColors[params.dataIndex],
        },
      },
    ],
  }
}

async function loadKline() {
  try {
    const res: any = await getStockKlineApi(code, Number(chartMode.value))
    const klines = res.data || []
    if (!chartRef.value) return
    if (!chartInstance.value) {
      chartInstance.value = init(chartRef.value)
    }
    if (klines.length) {
      chartInstance.value.setOption(buildChartOption(klines), true)
    } else {
      chartInstance.value.clear()
    }
  } catch (e) {
    console.error('加载K线失败', e)
  }
}

async function loadTrends() {
  try {
    const res: any = await getStockTrendsApi(code)
    const data = res.data || {}
    const trends = data.trends || []
    const preClose = data.preClose || 0
    if (!chartRef.value) return
    if (!chartInstance.value) {
      chartInstance.value = init(chartRef.value)
    }
    if (trends.length) {
      chartInstance.value.setOption(buildTrendsOption(trends, preClose), true)
    } else {
      chartInstance.value.clear()
    }
  } catch (e) {
    console.error('加载分时数据失败', e)
  }
}

function onChartModeChange() {
  if (chartMode.value === 'trends') {
    loadTrends()
  } else {
    loadKline()
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const detailRes: any = await getStockDetailApi(code)
    stock.value = detailRes.data
    await loadKline()
    checkWatch()
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  chartInstance.value?.dispose()
  chartInstance.value = undefined
})
</script>

<style scoped>
.price-info { margin-bottom: 16px; }
.price { font-size: 28px; font-weight: bold; margin-right: 12px; }
</style>
