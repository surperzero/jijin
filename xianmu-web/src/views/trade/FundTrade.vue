<template>
  <div>
    <el-page-header @back="$router.back()" title="基金交易" />
    <el-card style="margin-top:20px;max-width:600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="组合">
          <el-select v-model="form.portfolioId" placeholder="选择组合" style="width:100%">
            <el-option v-for="p in portfolios" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="基金">
          <el-autocomplete
            v-model="searchKeyword"
            :fetch-suggestions="handleSearch"
            placeholder="输入代码或名称搜索"
            @select="handleSelect"
            style="width:100%"
            :debounce="300"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="代码" v-if="form.code">
          <span>{{ form.code }} — {{ form.name }}</span>
        </el-form-item>
        <el-form-item label="净值" v-if="form.direction !== 3">
          <el-input-number v-model="form.nav" :min="0.001" :precision="4" style="width:100%" />
        </el-form-item>
        <el-form-item label="操作">
          <el-radio-group v-model="form.direction">
            <el-radio :value="1">加仓</el-radio>
            <el-radio :value="2">减仓</el-radio>
            <el-radio :value="3">定投</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 加仓 -->
        <template v-if="form.direction === 1">
          <el-form-item label="申购金额">
            <el-input-number v-model="form.amount" :min="10" :precision="2" style="width:100%" />
          </el-form-item>
          <el-form-item label="结算周期">
            <el-radio-group v-model="form.settleDays">
              <el-radio :value="1">T+1（普通基金）</el-radio>
              <el-radio :value="2">T+2（QDII/境外基金）</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="预估份额">
            <span style="font-size:18px;font-weight:bold;color:#409eff">
              {{ estimatedShares }} 份
            </span>
          </el-form-item>
        </template>

        <!-- 减仓 -->
        <template v-if="form.direction === 2">
          <el-form-item label="赎回份额">
            <el-input-number v-model="form.quantity" :min="0.0001" :precision="4" style="width:100%" />
          </el-form-item>
          <el-form-item label="结算周期">
            <el-radio-group v-model="form.settleDays">
              <el-radio :value="1">T+1（普通基金）</el-radio>
              <el-radio :value="2">T+2（QDII/境外基金）</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="预估金额">
            <span style="font-size:18px;font-weight:bold;color:#409eff">
              ¥{{ estimatedAmount }}
            </span>
          </el-form-item>
        </template>

        <!-- 定投 -->
        <template v-if="form.direction === 3">
          <el-form-item label="每期金额">
            <el-input-number v-model="dcaForm.amount" :min="10" :precision="2" style="width:100%" />
          </el-form-item>
          <el-form-item label="频率">
            <el-select v-model="dcaForm.frequency" style="width:100%">
              <el-option :value="0" label="每日" />
              <el-option :value="1" label="每周" />
              <el-option :value="2" label="每两周" />
              <el-option :value="3" label="每月" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="dcaForm.frequency !== 0" label="执行日">
            <el-input-number
              v-model="dcaForm.executeDay"
              :min="1"
              :max="dcaForm.frequency === 3 ? 28 : 7"
              :precision="0"
              style="width:100%"
            />
            <div style="color:#999;font-size:12px;margin-top:4px">
              {{ dcaForm.frequency === 3 ? '每月几号(1-28)' : '周几(1=周一, 7=周日)' }}
            </div>
          </el-form-item>
        </template>

        <el-form-item>
          <el-button
            :type="form.direction === 2 ? 'success' : 'danger'"
            @click="handleSubmit"
            :loading="loading"
            style="width:100%"
          >
            {{ form.direction === 1 ? '加仓' : form.direction === 2 ? '减仓' : '创建定投' }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 定投计划列表 -->
    <el-card v-if="dcaPlans.length" style="margin-top:20px;max-width:600px">
      <template #header><span>我的定投计划</span></template>
      <el-table :data="dcaPlans" size="small">
        <el-table-column prop="code" label="代码" width="90" />
        <el-table-column prop="name" label="名称" width="140" />
        <el-table-column prop="amount" label="每期金额" width="100" />
        <el-table-column label="频率" width="80">
          <template #default="{ row }">
            {{ row.frequency === 0 ? '每日' : row.frequency === 1 ? '每周' : row.frequency === 2 ? '每两周' : '每月' }}
          </template>
        </el-table-column>
        <el-table-column prop="nextExecuteDate" label="下次执行" width="110" />
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '执行中' : '已暂停' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" type="danger" size="small" link @click="handleCancelDca(row.id)">
              取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPortfolioListApi, buyFundApi, sellFundApi, createFundDcaPlanApi, getFundDcaPlansApi, cancelFundDcaPlanApi } from '@/api/trade'
import { searchMarketApi } from '@/api/market'

const route = useRoute()
const loading = ref(false)
const portfolios = ref<any[]>([])
const dcaPlans = ref<any[]>([])
const searchKeyword = ref('')
const form = reactive({
  portfolioId: null as number | null,
  code: (route.query.code as string) || '',
  name: (route.query.name as string) || '',
  nav: route.query.nav ? Number(route.query.nav) : 1,
  direction: route.query.direction ? Number(route.query.direction) : 1,
  amount: 1000,
  quantity: 100,
  settleDays: 1,
})
const dcaForm = reactive({
  amount: 500,
  frequency: 3,
  executeDay: 15,
})

if (form.code) {
  searchKeyword.value = `${form.code} - ${form.name}`
}

const estimatedShares = computed(() => {
  if (!form.nav || form.nav <= 0) return '0'
  return (form.amount / form.nav).toFixed(4)
})

const estimatedAmount = computed(() => {
  if (!form.nav || form.nav <= 0) return '0.00'
  return (form.quantity * form.nav).toFixed(2)
})

async function handleSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) {
    cb([])
    return
  }
  try {
    const res: any = await searchMarketApi(queryString)
    const funds = res.data?.funds || []
    const suggestions = funds.map((f: any) => ({
      value: `${f.fundCode} - ${f.fundName}`,
      code: f.fundCode,
      name: f.fundName,
      nav: f.nav,
    }))
    cb(suggestions)
  } catch {
    cb([])
  }
}

function handleSelect(item: any) {
  form.code = item.code
  form.name = item.name
  if (item.nav) {
    form.nav = Number(item.nav)
  }
}

async function loadDcaPlans() {
  try {
    const res: any = await getFundDcaPlansApi()
    dcaPlans.value = res.data || []
  } catch { /* ignore */ }
}

async function handleCancelDca(id: number) {
  await cancelFundDcaPlanApi(id)
  ElMessage.success('已取消定投')
  loadDcaPlans()
}

onMounted(async () => {
  const res: any = await getPortfolioListApi()
  portfolios.value = res.data || []
  if (portfolios.value.length) form.portfolioId = portfolios.value[0].id
  loadDcaPlans()
})

async function handleSubmit() {
  if (!form.portfolioId) { ElMessage.warning('请选择组合'); return }
  if (!form.code) { ElMessage.warning('请输入基金代码'); return }
  loading.value = true
  try {
    if (form.direction === 1) {
      // 加仓（申购）
      if (form.amount < 10) { ElMessage.warning('最低申购金额为10元'); loading.value = false; return }
      await buyFundApi({
        portfolioId: form.portfolioId,
        code: form.code,
        name: form.name,
        amount: form.amount,
        nav: form.nav,
        settleDays: form.settleDays,
      })
      ElMessage.success(`加仓下单成功，预计T+${form.settleDays}确认`)
    } else if (form.direction === 2) {
      // 减仓（赎回）
      if (form.quantity <= 0) { ElMessage.warning('赎回份额必须大于0'); loading.value = false; return }
      await sellFundApi({
        portfolioId: form.portfolioId,
        code: form.code,
        name: form.name,
        quantity: form.quantity,
        nav: form.nav,
        settleDays: form.settleDays,
      })
      ElMessage.success(`减仓下单成功，预计T+${form.settleDays}确认`)
    } else {
      // 定投
      if (dcaForm.amount < 10) { ElMessage.warning('最低定投金额为10元'); loading.value = false; return }
      await createFundDcaPlanApi({
        portfolioId: form.portfolioId,
        code: form.code,
        name: form.name,
        amount: dcaForm.amount,
        frequency: dcaForm.frequency,
        executeDay: dcaForm.executeDay,
      })
      ElMessage.success('定投计划创建成功')
      loadDcaPlans()
    }
  } finally {
    loading.value = false
  }
}
</script>
