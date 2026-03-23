<template>
  <div>
    <h3 style="margin-bottom:16px">发现</h3>

    <!-- 搜索框 -->
    <el-card style="margin-bottom:16px">
      <el-input
        v-model="keyword"
        placeholder="搜索公开组合、投资足迹..."
        clearable
        @keyup.enter="handleSearch"
      >
        <template #append>
          <el-button :icon="Search" @click="handleSearch">搜索</el-button>
        </template>
      </el-input>
    </el-card>

    <!-- Tab 切换 -->
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- 组合 -->
      <el-tab-pane label="公开组合" name="portfolios">
        <el-card>
          <div v-if="portfolios.length" style="display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:16px">
            <el-card v-for="p in portfolios" :key="p.id" shadow="hover" style="cursor:pointer" @click="$router.push(`/portfolio/${p.id}`)">
              <template #header>
                <div style="display:flex;justify-content:space-between;align-items:center">
                  <span style="font-weight:bold">{{ p.name }}</span>
                  <el-tag v-if="p.type === 1" size="small">基金</el-tag>
                  <el-tag v-else size="small" type="warning">股票</el-tag>
                </div>
              </template>
              <div style="display:flex;flex-direction:column;gap:8px">
                <div>
                  <span style="color:#909399">总资产：</span>
                  <span style="font-weight:bold">{{ (p.totalAmount ?? 0).toFixed(2) }}</span>
                </div>
                <div>
                  <span style="color:#909399">收益率：</span>
                  <span :style="{ color: (p.profitRate ?? 0) >= 0 ? '#67C23A' : '#F56C6C', fontWeight: 'bold' }">
                    {{ ((p.profitRate ?? 0) * 100).toFixed(2) }}%
                  </span>
                </div>
                <div>
                  <span style="color:#909399">用户ID：</span>
                  <span>{{ p.userId }}</span>
                </div>
              </div>
            </el-card>
          </div>
          <el-empty v-else description="暂无结果" />
          <div v-if="portfolioTotal > portfolios.length" style="margin-top:16px;text-align:center">
            <el-button @click="loadMorePortfolios">加载更多</el-button>
          </div>
        </el-card>
      </el-tab-pane>

      <!-- 投资足迹 -->
      <el-tab-pane label="投资足迹" name="footprints">
        <el-card>
          <el-timeline v-if="footprints.length">
            <el-timeline-item v-for="f in footprints" :key="f.id" :timestamp="f.tradeDate" placement="top">
              <el-card shadow="hover">
                <div style="display:flex;justify-content:space-between;align-items:center">
                  <div>
                    <el-tag v-if="f.actionType === 1" type="success" size="small">加仓</el-tag>
                    <el-tag v-else type="danger" size="small">减仓</el-tag>
                    <el-tag v-if="f.assetType === 1" size="small" style="margin-left:8px">基金</el-tag>
                    <el-tag v-else size="small" type="warning" style="margin-left:8px">股票</el-tag>
                    <span style="margin-left:12px;font-weight:bold">{{ f.code }} - {{ f.name }}</span>
                  </div>
                  <div style="color:#909399">
                    <span>数量：{{ f.quantity }}</span>
                    <span style="margin-left:16px">金额：{{ (f.amount ?? 0).toFixed(2) }}</span>
                    <span style="margin-left:16px">用户ID：{{ f.userId }}</span>
                  </div>
                </div>
              </el-card>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无结果" />
          <div v-if="footprintTotal > footprints.length" style="margin-top:16px;text-align:center">
            <el-button @click="loadMoreFootprints">加载更多</el-button>
          </div>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { searchPortfoliosApi, searchFootprintsApi } from '@/api/discover'

const keyword = ref('')
const activeTab = ref('portfolios')
const portfolios = ref<any[]>([])
const footprints = ref<any[]>([])
const portfolioPage = ref(1)
const footprintPage = ref(1)
const portfolioTotal = ref(0)
const footprintTotal = ref(0)
const pageSize = 20

onMounted(() => { loadPortfolios() })

function handleTabChange(tab: string) {
  if (tab === 'portfolios' && portfolios.value.length === 0) {
    loadPortfolios()
  } else if (tab === 'footprints' && footprints.value.length === 0) {
    loadFootprints()
  }
}

function handleSearch() {
  portfolioPage.value = 1
  footprintPage.value = 1
  if (activeTab.value === 'portfolios') {
    loadPortfolios()
  } else {
    loadFootprints()
  }
}

async function loadPortfolios() {
  const res: any = await searchPortfoliosApi(keyword.value, portfolioPage.value, pageSize)
  if (portfolioPage.value === 1) {
    portfolios.value = res.data?.records || []
  } else {
    portfolios.value.push(...(res.data?.records || []))
  }
  portfolioTotal.value = res.data?.total || 0
}

async function loadFootprints() {
  const res: any = await searchFootprintsApi(keyword.value, footprintPage.value, pageSize)
  if (footprintPage.value === 1) {
    footprints.value = res.data?.records || []
  } else {
    footprints.value.push(...(res.data?.records || []))
  }
  footprintTotal.value = res.data?.total || 0
}

function loadMorePortfolios() {
  portfolioPage.value++
  loadPortfolios()
}

function loadMoreFootprints() {
  footprintPage.value++
  loadFootprints()
}
</script>
