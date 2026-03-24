<template>
  <div class="watchlist-page">
    <div class="watchlist-layout">
      <!-- 左侧分组 -->
      <div class="group-panel">
        <div class="group-item" :class="{ active: activeGroupId === null }" @click="activeGroupId = null">
          <span>全部自选</span>
        </div>
        <div v-for="g in groups" :key="g.id" class="group-item" :class="{ active: activeGroupId === g.id }" @click="activeGroupId = g.id">
          <span v-if="editingGroupId !== g.id">{{ g.name }}</span>
          <el-input v-else v-model="editingName" size="small" @keyup.enter="confirmRename(g)" @blur="confirmRename(g)" />
          <span class="group-actions" v-if="editingGroupId !== g.id">
            <el-icon @click.stop="startRename(g)"><Edit /></el-icon>
            <el-icon @click.stop="handleDeleteGroup(g)"><Delete /></el-icon>
          </span>
        </div>
        <el-button text type="primary" @click="handleCreateGroup" style="margin-top:8px;width:100%">+ 新建分组</el-button>
      </div>
      <!-- 右侧列表 -->
      <div class="stock-panel">
        <div class="toolbar">
          <el-autocomplete
            v-model="searchKeyword"
            :fetch-suggestions="handleSearch"
            placeholder="搜索添加自选"
            clearable
            style="width:300px"
            @select="handleAddFromSearch"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
              <el-tag size="small" style="margin-left:8px">{{ item.type === 1 ? '基金' : '股票' }}</el-tag>
            </template>
          </el-autocomplete>
          <el-button :icon="Refresh" circle @click="loadStocks" :loading="loading" />
        </div>
        <el-table :data="stockList" v-loading="loading" style="width:100%" empty-text="暂无自选">
          <el-table-column label="代码" width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="goDetail(row)">{{ row.code }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="160" />
          <el-table-column label="类型" width="80">
            <template #default="{ row }">
              <el-tag :type="row.type === 1 ? 'warning' : 'primary'" size="small">{{ row.type === 1 ? '基金' : '股票' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="现价" width="120">
            <template #default="{ row }">
              {{ quotes[row.code]?.price ?? '--' }}
            </template>
          </el-table-column>
          <el-table-column label="涨跌幅" width="120">
            <template #default="{ row }">
              <span :class="getChangePctClass(row.code)">{{ formatChangePct(row.code) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button text type="danger" size="small" @click="handleRemove(row)">删除</el-button>
              <el-button text type="primary" size="small" @click="goDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Edit, Delete, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatPercent } from '@/utils/format'
import { searchMarketApi } from '@/api/market'
import {
  getWatchlistGroupsApi, createWatchlistGroupApi, renameWatchlistGroupApi,
  deleteWatchlistGroupApi, getWatchlistStocksApi, addWatchlistStockApi, removeWatchlistStockApi
} from '@/api/trade'

const router = useRouter()
const loading = ref(false)
const groups = ref<any[]>([])
const activeGroupId = ref<number | null>(null)
const stockList = ref<any[]>([])
const quotes = ref<Record<string, any>>({})
const searchKeyword = ref('')
const editingGroupId = ref<number | null>(null)
const editingName = ref('')

interface SearchSuggestion {
  value: string
  code: string
  name: string
  type: 1 | 2
}

// 分组
async function loadGroups() {
  const res: any = await getWatchlistGroupsApi()
  groups.value = res.data || []
}

async function handleCreateGroup() {
  const { value } = await ElMessageBox.prompt('请输入分组名称', '新建分组', { confirmButtonText: '确定', cancelButtonText: '取消' })
  if (!value?.trim()) return
  await createWatchlistGroupApi(value.trim())
  ElMessage.success('创建成功')
  await loadGroups()
}
function startRename(g: any) {
  editingGroupId.value = g.id
  editingName.value = g.name
}

async function confirmRename(g: any) {
  if (editingGroupId.value !== g.id) return
  const name = editingName.value.trim()
  editingGroupId.value = null
  if (!name || name === g.name) return
  await renameWatchlistGroupApi(g.id, name)
  ElMessage.success('重命名成功')
  await loadGroups()
}

async function handleDeleteGroup(g: any) {
  await ElMessageBox.confirm(`删除分组「${g.name}」将同时删除组内所有自选，确定？`, '删除分组', { type: 'warning' })
  await deleteWatchlistGroupApi(g.id)
  ElMessage.success('删除成功')
  if (activeGroupId.value === g.id) activeGroupId.value = null
  await loadGroups()
  await loadStocks()
}

// 自选列表
async function loadStocks() {
  loading.value = true
  try {
    const res: any = await getWatchlistStocksApi(activeGroupId.value ?? undefined)
    stockList.value = res.data?.stocks || []
    quotes.value = res.data?.quotes || {}
  } finally {
    loading.value = false
  }
}

function getChangePctClass(code: string) {
  const pct = quotes.value[code]?.changePct
  if (pct == null) return ''
  return pct >= 0 ? 'rise' : 'fall'
}

function formatChangePct(code: string) {
  const pct = quotes.value[code]?.changePct
  return formatPercent(pct)
}
// 搜索添加
async function handleSearch(query: string, cb: (items: SearchSuggestion[]) => void) {
  if (!query?.trim()) { cb([]); return }
  try {
    const res: any = await searchMarketApi(query.trim())
    const data = res.data || {}
    const funds = (data.funds || []).map((item: any) => ({
      value: item.fundCode + ' ' + item.fundName,
      code: item.fundCode,
      name: item.fundName,
      type: 1,
    }))
    const stocks = (data.stocks || []).map((item: any) => ({
      value: item.stockCode + ' ' + item.stockName,
      code: item.stockCode,
      name: item.stockName,
      type: 2,
    }))
    cb([...funds, ...stocks])
  } catch {
    cb([])
  }
}

async function handleAddFromSearch(item: SearchSuggestion) {
  searchKeyword.value = ''
  const targetGroupId = activeGroupId.value ?? groups.value[0]?.id
  if (!targetGroupId) {
    ElMessage.warning('请先创建一个分组')
    return
  }
  try {
    await addWatchlistStockApi({ groupId: targetGroupId, code: item.code, name: item.name, type: item.type })
    ElMessage.success('添加成功')
    await loadStocks()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '添加失败')
  }
}

async function handleRemove(row: any) {
  await ElMessageBox.confirm(`确定删除自选「${row.name}」？`, '删除自选', { type: 'warning' })
  await removeWatchlistStockApi(row.id)
  ElMessage.success('已删除')
  await loadStocks()
}

function goDetail(row: any) {
  if (row.type === 1) {
    router.push(`/market/fund/${row.code}`)
  } else {
    router.push(`/market/stock/${row.code}`)
  }
}

watch(activeGroupId, () => loadStocks())

onMounted(async () => {
  await loadGroups()
  await loadStocks()
})
</script>

<style scoped>
.watchlist-layout {
  display: flex;
  gap: 16px;
  min-height: 500px;
}
.group-panel {
  width: 200px;
  flex-shrink: 0;
  background: var(--xm-bg-card);
  border-radius: var(--xm-radius);
  padding: 12px;
  border: 1px solid var(--xm-border);
  box-shadow: var(--xm-shadow);
}
.group-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  border-radius: var(--xm-radius-sm);
  cursor: pointer;
  margin-bottom: 4px;
  font-size: 14px;
  transition: all 0.2s;
}
.group-item:hover { background: var(--xm-primary-bg); }
.group-item.active { background: var(--xm-primary-glow); color: var(--xm-primary); font-weight: 600; }
.group-actions { display: flex; gap: 6px; font-size: 14px; color: var(--xm-text-secondary); }
.group-actions .el-icon:hover { color: var(--xm-primary); }
.stock-panel { flex: 1; }
.toolbar { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
</style>
