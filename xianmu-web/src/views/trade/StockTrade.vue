<template>
  <div>
    <el-page-header @back="$router.back()" title="股票交易" />
    <el-card style="margin-top:20px;max-width:600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="组合">
          <el-select v-model="form.portfolioId" placeholder="选择组合" style="width:100%">
            <el-option v-for="p in portfolios" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="股票">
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
        <el-form-item label="方向">
          <el-radio-group v-model="form.direction">
            <el-radio :value="1">买入</el-radio>
            <el-radio :value="2">卖出</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="form.price" :min="0.01" :precision="4" style="width:100%" />
        </el-form-item>
        <el-form-item label="数量(股)">
          <el-input-number v-model="form.quantity" :min="1" :step="100" :precision="0" style="width:100%" />
        </el-form-item>
        <el-form-item label="预估金额">
          <span style="font-size:18px;font-weight:bold;color:#409eff">
            ¥{{ estimatedAmount }}
          </span>
        </el-form-item>
        <el-form-item>
          <el-button :type="form.direction === 1 ? 'danger' : 'success'" @click="handleSubmit" :loading="loading" style="width:100%">
            {{ form.direction === 1 ? '买入' : '卖出' }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPortfolioListApi, placeStockOrderApi } from '@/api/trade'
import { searchMarketApi } from '@/api/market'

const route = useRoute()
const loading = ref(false)
const portfolios = ref<any[]>([])
const searchKeyword = ref('')
const form = reactive({
  portfolioId: null as number | null,
  code: (route.query.code as string) || '',
  name: (route.query.name as string) || '',
  direction: 1,
  price: route.query.price ? Number(route.query.price) : 10,
  quantity: 100,
})

if (form.code) {
  searchKeyword.value = `${form.code} - ${form.name}`
}

const estimatedAmount = computed(() => {
  return (form.price * form.quantity).toFixed(2)
})

async function handleSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) {
    cb([])
    return
  }
  try {
    const res: any = await searchMarketApi(queryString)
    const stocks = res.data?.stocks || []
    const suggestions = stocks.map((s: any) => ({
      value: `${s.stockCode} - ${s.stockName}`,
      code: s.stockCode,
      name: s.stockName,
      price: s.currentPrice,
    }))
    cb(suggestions)
  } catch {
    cb([])
  }
}

function handleSelect(item: any) {
  form.code = item.code
  form.name = item.name
  if (item.price) {
    form.price = Number(item.price)
  }
}

onMounted(async () => {
  const res: any = await getPortfolioListApi()
  portfolios.value = res.data || []
  if (portfolios.value.length) form.portfolioId = portfolios.value[0].id
})

async function handleSubmit() {
  if (!form.portfolioId) { ElMessage.warning('请选择组合'); return }
  if (!form.code) { ElMessage.warning('请输入股票代码'); return }
  if (form.quantity < 1 || form.quantity !== Math.floor(form.quantity)) {
    ElMessage.warning('股票数量必须为正整数'); return
  }
  loading.value = true
  try {
    await placeStockOrderApi(form)
    ElMessage.success('下单成功')
  } finally {
    loading.value = false
  }
}
</script>
