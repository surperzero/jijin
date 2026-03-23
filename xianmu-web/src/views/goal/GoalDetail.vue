<template>
  <div v-loading="loading">
    <el-page-header @back="$router.back()" :title="goal?.name || '目标详情'" />
    <el-card style="margin-top:20px" v-if="progress">
      <el-progress :percentage="progress.progressRate || 0" :stroke-width="20" style="margin-bottom:16px" />
      <el-row :gutter="20">
        <el-col :span="8"><el-statistic title="当前金额" :value="progress.currentAmount || 0" prefix="¥" /></el-col>
        <el-col :span="8"><el-statistic title="目标金额" :value="progress.targetAmount || 0" prefix="¥" /></el-col>
        <el-col :span="8"><el-statistic title="完成度" :value="progress.progressRate || 0" suffix="%" /></el-col>
      </el-row>
    </el-card>

    <!-- 关联组合 -->
    <el-card style="margin-top:16px">
      <template #header>
        <div style="display:flex;justify-content:space-between">
          <span>关联组合</span>
          <div>
            <el-button size="small" type="primary" @click="handleShowUnlinked">添加现有组合</el-button>
            <el-button size="small" type="success" @click="showCreatePortfolio = true">新建组合</el-button>
          </div>
        </div>
      </template>
      <el-table :data="portfolios">
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="totalAmount" label="总资产" />
        <el-table-column prop="totalProfit" label="总收益" />
        <el-table-column label="收益率">
          <template #default="{ row }">{{ row.profitRate != null ? row.profitRate + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="danger" @click="handleUnbind(row.id)">解绑</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!portfolios.length" description="暂无关联组合" />
    </el-card>

    <!-- 添加现有组合弹窗 -->
    <el-dialog v-model="showUnlinked" title="添加现有组合" width="500px">
      <el-table :data="unlinkedPortfolios" v-loading="unlinkedLoading">
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="totalAmount" label="总资产" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="handleBind(row.id)">绑定</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!unlinkedLoading && !unlinkedPortfolios.length" description="没有可绑定的组合" />
    </el-dialog>

    <!-- 新建组合弹窗 -->
    <el-dialog v-model="showCreatePortfolio" title="新建组合" width="400px">
      <el-form :model="portfolioForm" label-width="80px">
        <el-form-item label="名称"><el-input v-model="portfolioForm.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="portfolioForm.description" type="textarea" /></el-form-item>
        <el-form-item label="初始金额"><el-input-number v-model="portfolioForm.initialAmount" :min="0" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreatePortfolio = false">取消</el-button>
        <el-button type="primary" @click="handleCreatePortfolio">创建并绑定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getGoalDetailApi, getGoalProgressApi,
  getGoalPortfoliosApi, getUnlinkedPortfoliosApi, bindPortfolioApi, unbindPortfolioApi,
} from '@/api/goal'
import { createPortfolioApi } from '@/api/trade'

const route = useRoute()
const id = Number(route.params.id)
const loading = ref(false)
const goal = ref<any>(null)
const progress = ref<any>(null)

const portfolios = ref<any[]>([])
const showUnlinked = ref(false)
const unlinkedPortfolios = ref<any[]>([])
const unlinkedLoading = ref(false)
const showCreatePortfolio = ref(false)
const portfolioForm = reactive({ name: '', description: '', initialAmount: 0 })

onMounted(async () => {
  loading.value = true
  try {
    const [gRes, pRes, pfRes]: any[] = await Promise.all([
      getGoalDetailApi(id), getGoalProgressApi(id), getGoalPortfoliosApi(id),
    ])
    goal.value = gRes.data
    progress.value = pRes.data
    portfolios.value = pfRes.data || []
  } finally { loading.value = false }
})

async function refreshPortfolios() {
  const [pfRes, pRes]: any[] = await Promise.all([
    getGoalPortfoliosApi(id), getGoalProgressApi(id),
  ])
  portfolios.value = pfRes.data || []
  progress.value = pRes.data
}

async function handleShowUnlinked() {
  showUnlinked.value = true
  unlinkedLoading.value = true
  try {
    const res: any = await getUnlinkedPortfoliosApi(id)
    unlinkedPortfolios.value = res.data || []
  } finally { unlinkedLoading.value = false }
}

async function handleBind(portfolioId: number) {
  await bindPortfolioApi(id, portfolioId)
  ElMessage.success('绑定成功')
  showUnlinked.value = false
  await refreshPortfolios()
}

async function handleUnbind(portfolioId: number) {
  await unbindPortfolioApi(id, portfolioId)
  ElMessage.success('已解绑')
  await refreshPortfolios()
}

async function handleCreatePortfolio() {
  if (!portfolioForm.name) {
    ElMessage.warning('请输入组合名称')
    return
  }
  const res: any = await createPortfolioApi({
    name: portfolioForm.name,
    description: portfolioForm.description,
    initialAmount: portfolioForm.initialAmount,
  })
  const newId = res.data?.id
  if (newId) {
    await bindPortfolioApi(id, newId)
  }
  ElMessage.success('创建并绑定成功')
  showCreatePortfolio.value = false
  portfolioForm.name = ''
  portfolioForm.description = ''
  portfolioForm.initialAmount = 0
  await refreshPortfolios()
}
</script>
