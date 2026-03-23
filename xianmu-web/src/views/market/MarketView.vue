<template>
  <div class="market">
    <el-tabs v-model="activeTab" @tab-change="loadData">
      <el-tab-pane label="股票" name="stock">
        <el-table :data="stocks" v-loading="loading" @row-click="(row: any) => $router.push(`/market/stock/${row.stockCode}`)">
          <el-table-column prop="stockCode" label="代码" width="100" />
          <el-table-column prop="stockName" label="名称" width="120" />
          <el-table-column prop="currentPrice" label="现价" width="100" />
          <el-table-column label="涨跌幅" width="100">
            <template #default="{ row }">
              <span :class="row.changePct >= 0 ? 'rise' : 'fall'">{{ formatPercent(row.changePct) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="volume" label="成交量" />
          <el-table-column prop="marketCap" label="市值(亿)" />
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="基金" name="fund">
        <el-table :data="funds" v-loading="loading" @row-click="(row: any) => $router.push(`/market/fund/${row.fundCode}`)">
          <el-table-column prop="fundCode" label="代码" width="100" />
          <el-table-column prop="fundName" label="名称" width="200" />
          <el-table-column prop="fundType" label="类型" width="100" />
          <el-table-column prop="nav" label="净值" width="100" />
          <el-table-column label="日涨幅" width="100">
            <template #default="{ row }">
              <span :class="row.dayGrowth >= 0 ? 'rise' : 'fall'">{{ formatPercent(row.dayGrowth) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="fundSize" label="规模(亿)" />
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-pagination
      v-model:current-page="page"
      :page-size="20"
      :total="total"
      layout="prev, pager, next"
      @current-change="loadData"
      style="margin-top: 16px; justify-content: center;"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getStockListApi, getFundListApi } from '@/api/market'
import { formatPercent } from '@/utils/format'

const activeTab = ref('stock')
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const stocks = ref<any[]>([])
const funds = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    if (activeTab.value === 'stock') {
      const res: any = await getStockListApi({ page: page.value, size: 20 })
      stocks.value = res.data?.records || []
      total.value = res.data?.total || 0
    } else {
      const res: any = await getFundListApi({ page: page.value, size: 20 })
      funds.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.market { padding: 0; }
</style>
