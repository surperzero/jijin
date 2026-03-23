<template>
  <div v-loading="loading">
    <div style="display:flex;align-items:center;gap:12px">
      <el-page-header @back="$router.back()" :title="portfolio?.name || '组合详情'" />
      <el-button :icon="Refresh" :loading="refreshing" circle size="small" @click="handleRefresh" title="刷新行情" />
      <el-button v-if="portfolio?.type === 3" type="primary" size="small" @click="showAddFund = true">添加基金</el-button>
    </div>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="4">
        <el-statistic title="总资产" :value="summary.totalAmount" prefix="¥" />
      </el-col>
      <el-col :span="5">
        <div class="el-statistic"><div class="el-statistic__head">当日收益</div>
          <div class="el-statistic__content">
            <span :class="summary.todayProfit >= 0 ? 'rise' : 'fall'">¥{{ formatMoney(summary.todayProfit) }}</span>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="el-statistic"><div class="el-statistic__head">当日收益率</div>
          <div class="el-statistic__content">
            <span :class="summary.todayProfitRate >= 0 ? 'rise' : 'fall'">{{ formatPercent(summary.todayProfitRate) }}</span>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="el-statistic"><div class="el-statistic__head">总收益</div>
          <div class="el-statistic__content">
            <span :class="summary.totalProfit >= 0 ? 'rise' : 'fall'">¥{{ formatMoney(summary.totalProfit) }}</span>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="el-statistic"><div class="el-statistic__head">总收益率</div>
          <div class="el-statistic__content">
            <span :class="summary.profitRate >= 0 ? 'rise' : 'fall'">{{ formatPercent(summary.profitRate) }}</span>
          </div>
        </div>
      </el-col>
    </el-row>
    <el-tabs v-model="activeTab" style="margin-top:20px">
      <el-tab-pane label="持仓明细" name="positions">
        <el-table :data="positions">
          <el-table-column label="代码" width="100">
            <template #default="{ row }">
              <router-link :to="row.type === 1 ? `/market/fund/${row.code}` : `/market/stock/${row.code}`" style="color:#409eff;text-decoration:none">{{ row.code }}</router-link>
            </template>
          </el-table-column>
          <el-table-column label="名称" min-width="140">
            <template #default="{ row }">
              <router-link :to="row.type === 1 ? `/market/fund/${row.code}` : `/market/stock/${row.code}`" style="color:#409eff;text-decoration:none">{{ row.name }}</router-link>
              <el-tag v-if="row.settleDays === 2" size="small" type="warning" style="margin-left:4px">T+2</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="quantity" label="份额" width="100" />
          <el-table-column prop="avgCost" label="成本价" width="100" />
          <el-table-column prop="currentPrice" label="现价" width="100" />
          <el-table-column prop="marketValue" label="市值" width="120" />
          <el-table-column label="当日收益" width="110">
            <template #default="{ row }">
              <span :class="(row.todayProfit || 0) >= 0 ? 'rise' : 'fall'">{{ formatMoney(row.todayProfit || 0) }}</span>
              <el-tooltip v-if="row.settleDays === 2" content="QDII基金数据延迟一天" placement="top">
                <el-icon style="margin-left:2px;color:#E6A23C;vertical-align:middle"><Warning /></el-icon>
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column label="日涨跌" width="90">
            <template #default="{ row }">
              <span :class="(row.todayProfitRate || 0) >= 0 ? 'rise' : 'fall'">{{ formatPercent(row.todayProfitRate || 0) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="总收益" width="110">
            <template #default="{ row }">
              <span :class="row.profit >= 0 ? 'rise' : 'fall'">{{ formatMoney(row.profit) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="收益率" width="100">
            <template #default="{ row }">
              <span :class="row.profitRate >= 0 ? 'rise' : 'fall'">{{ formatPercent(row.profitRate || 0) }}</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!positions.length" description="暂无持仓" />
      </el-tab-pane>
      <el-tab-pane label="交易记录" name="orders">
        <el-table :data="orders" v-loading="ordersLoading" stripe>
          <el-table-column prop="orderNo" label="订单号" width="180" show-overflow-tooltip />
          <el-table-column prop="code" label="代码" width="90" />
          <el-table-column prop="name" label="名称" width="120" />
          <el-table-column label="类型" width="70">
            <template #default="{ row }">
              <el-tag :type="row.type === 2 ? 'warning' : 'primary'" size="small">
                {{ row.type === 2 ? '股票' : '基金' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="方向" width="70">
            <template #default="{ row }">
              <el-tag :type="row.direction === 1 ? 'danger' : 'success'" size="small">
                {{ row.direction === 1 ? '买入' : '卖出' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="price" label="价格" width="90" />
          <el-table-column prop="quantity" label="数量" width="90" />
          <el-table-column prop="amount" label="金额" width="100" />
          <el-table-column label="状态" width="80">
            <template #default="{ row }">
              <el-tag v-if="row.status === 1" type="warning" size="small">待确认</el-tag>
              <el-tag v-else-if="row.status === 2" type="success" size="small">已成交</el-tag>
              <el-tag v-else type="info" size="small">已撤单</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="时间" width="160" />
        </el-table>
        <el-pagination
          v-if="ordersTotal > 20"
          v-model:current-page="ordersPage"
          :page-size="20"
          :total="ordersTotal"
          layout="prev,pager,next"
          @current-change="loadOrders"
          style="margin-top:16px"
        />
        <el-empty v-if="!orders.length && !ordersLoading" description="暂无交易记录" />
      </el-tab-pane>
    </el-tabs>

    <!-- 自持基金添加对话框 -->
    <el-dialog v-model="showAddFund" title="添加自持基金" width="420px">
      <el-form :model="addForm" label-width="80px">
        <el-form-item label="基金">
          <el-autocomplete
            v-model="addSearchKeyword"
            :fetch-suggestions="handleAddSearch"
            placeholder="输入代码或名称搜索"
            @select="handleAddSelect"
            style="width:100%"
            :debounce="300"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="代码" v-if="addForm.code">
          <span>{{ addForm.code }} — {{ addForm.name }}</span>
        </el-form-item>
        <el-form-item label="持有金额">
          <el-input-number v-model="addForm.amount" :min="1" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="持有收益">
          <el-input-number v-model="addForm.profit" :precision="2" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddFund = false">取消</el-button>
        <el-button type="primary" :loading="addLoading" @click="handleAddFund">确认添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Refresh, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getPortfolioDetailApi, getPositionsApi, refreshPortfolioApi, addSelfHeldPositionApi, getPortfolioOrdersApi } from '@/api/trade'
import { searchMarketApi } from '@/api/market'
import { formatMoney, formatPercent } from '@/utils/format'

const route = useRoute()
const id = Number(route.params.id)
const loading = ref(false)
const refreshing = ref(false)
const portfolio = ref<any>(null)
const positions = ref<any[]>([])
const activeTab = ref('positions')

// 交易记录
const orders = ref<any[]>([])
const ordersTotal = ref(0)
const ordersPage = ref(1)
const ordersLoading = ref(false)
// 从持仓数据实时聚合汇总统计
const summary = computed(() => {
  const pos = positions.value
  const totalAmount = pos.reduce((s, p) => s + (Number(p.marketValue) || 0), 0)
  const todayProfit = pos.reduce((s, p) => s + (Number(p.todayProfit) || 0), 0)
  const totalProfit = pos.reduce((s, p) => s + (Number(p.profit) || 0), 0)
  const yesterdayValue = totalAmount - todayProfit
  const todayProfitRate = yesterdayValue > 0 ? (todayProfit / yesterdayValue * 100) : 0
  const totalCost = pos.reduce((s, p) => s + ((Number(p.avgCost) || 0) * (Number(p.quantity) || 0)), 0)
  const profitRate = totalCost > 0 ? (totalProfit / totalCost * 100) : 0
  return { totalAmount, todayProfit, todayProfitRate, totalProfit, profitRate }
})

// 自持基金添加
const showAddFund = ref(false)
const addLoading = ref(false)
const addSearchKeyword = ref('')
const addForm = reactive({ code: '', name: '', amount: 1000, profit: 0 })

async function loadData() {
  const [pRes, posRes]: any[] = await Promise.all([
    getPortfolioDetailApi(id),
    getPositionsApi(id),
  ])
  portfolio.value = pRes.data
  positions.value = posRes.data || []

}

onMounted(async () => {
  loading.value = true
  try {
    await loadData()
  } finally {
    loading.value = false
  }
})

watch(activeTab, (newTab) => {
  if (newTab === 'orders' && orders.value.length === 0) {
    loadOrders()
  }
})

async function loadOrders() {
  ordersLoading.value = true
  try {
    const res: any = await getPortfolioOrdersApi(id, ordersPage.value, 20)
    orders.value = res.data?.records || []
    ordersTotal.value = res.data?.total || 0
  } finally {
    ordersLoading.value = false
  }
}

async function handleRefresh() {
  refreshing.value = true
  try {
    await refreshPortfolioApi(id)
    await loadData()
  } finally {
    refreshing.value = false
  }
}

async function handleAddSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) { cb([]); return }
  try {
    const res: any = await searchMarketApi(queryString)
    const funds = res.data?.funds || []
    cb(funds.map((f: any) => ({
      value: `${f.fundCode} - ${f.fundName}`,
      code: f.fundCode,
      name: f.fundName,
    })))
  } catch { cb([]) }
}

function handleAddSelect(item: any) {
  addForm.code = item.code
  addForm.name = item.name
}

async function handleAddFund() {
  if (!addForm.code) { ElMessage.warning('请选择基金'); return }
  if (addForm.amount <= 0) { ElMessage.warning('持有金额必须大于0'); return }
  addLoading.value = true
  try {
    await addSelfHeldPositionApi({
      portfolioId: id,
      code: addForm.code,
      name: addForm.name,
      amount: addForm.amount,
      profit: addForm.profit,
    })
    ElMessage.success('添加成功')
    showAddFund.value = false
    addForm.code = ''; addForm.name = ''; addForm.amount = 1000; addForm.profit = 0
    addSearchKeyword.value = ''
    await loadData()
  } finally {
    addLoading.value = false
  }
}
</script>
