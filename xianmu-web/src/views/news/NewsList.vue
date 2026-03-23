<template>
  <div class="news-page">
    <div class="page-header">
      <h2>全球视野</h2>
      <el-button :icon="Refresh" circle @click="refreshAll" :loading="loading" />
    </div>
    <el-tabs v-model="tab" @tab-change="onTabChange">
      <el-tab-pane label="财经资讯" name="news">
        <div class="category-bar">
          <el-radio-group v-model="category" size="small" @change="onCategoryChange">
            <el-radio-button :value="0">全部</el-radio-button>
            <el-radio-button :value="1">股票</el-radio-button>
            <el-radio-button :value="2">基金</el-radio-button>
            <el-radio-button :value="3">宏观</el-radio-button>
            <el-radio-button :value="4">行业</el-radio-button>
          </el-radio-group>
        </div>
        <div v-loading="loading">
          <div v-for="n in newsList" :key="n.id" class="news-item" @click="openNews(n)">
            <div class="news-title">{{ n.title }}</div>
            <div class="news-digest" v-if="n.content && n.content !== n.title">{{ n.content }}</div>
            <div class="news-meta">
              <el-tag size="small" :type="categoryTag(n.category)">{{ categoryLabel(n.category) }}</el-tag>
              <span class="source">{{ n.source }}</span>
              <span class="time">{{ formatTime(n.publishTime) }}</span>
            </div>
          </div>
          <el-empty v-if="!loading && !newsList.length" description="暂无资讯" />
          <el-pagination
            v-model:current-page="page" :page-size="20" :total="total"
            layout="prev,pager,next" @current-change="loadNews"
            style="margin-top:16px;justify-content:center"
          />
        </div>
      </el-tab-pane>
      <el-tab-pane label="7x24快讯" name="flash">
        <div v-loading="flashLoading" class="flash-timeline">
          <div v-for="f in flashList" :key="f.id" class="flash-item">
            <div class="flash-dot" :class="{ important: f.importance >= 2 }"></div>
            <div class="flash-content">
              <div class="flash-time">
                <span>{{ formatTime(f.publishTime) }}</span>
                <el-tag v-if="f.importance >= 2" type="danger" size="small">重要</el-tag>
              </div>
              <div class="flash-text">{{ f.content }}</div>
            </div>
          </div>
          <el-empty v-if="!flashLoading && !flashList.length" description="暂无快讯" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { getNewsListApi, getFlashNewsApi } from '@/api/news'

const tab = ref('news')
const loading = ref(false)
const flashLoading = ref(false)
const newsList = ref<any[]>([])
const flashList = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const category = ref(0)

async function loadNews() {
  loading.value = true
  try {
    const params: any = { page: page.value, size: 20 }
    if (category.value > 0) params.category = category.value
    const res: any = await getNewsListApi(params)
    newsList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function loadFlash() {
  flashLoading.value = true
  try {
    const res: any = await getFlashNewsApi()
    flashList.value = res.data || []
  } finally {
    flashLoading.value = false
  }
}

function onCategoryChange() {
  page.value = 1
  loadNews()
}

function onTabChange(t: string) {
  if (t === 'flash' && !flashList.value.length) loadFlash()
}

function refreshAll() {
  loadNews()
  loadFlash()
}

function openNews(n: any) {
  if (n.sourceUrl) {
    window.open(n.sourceUrl, '_blank')
  }
}

const categoryMap: Record<number, string> = { 1: '股票', 2: '基金', 3: '宏观', 4: '行业' }
const categoryTagMap: Record<number, string> = { 1: 'primary', 2: 'warning', 3: 'danger', 4: 'success' }

function categoryLabel(c: number) { return categoryMap[c] || '综合' }
function categoryTag(c: number) { return (categoryTagMap[c] || 'info') as any }

function formatTime(t: string) {
  if (!t) return ''
  const d = new Date(t.replace(' ', 'T'))
  const now = new Date()
  const diff = now.getTime() - d.getTime()
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return t.substring(0, 16)
}

onMounted(() => { loadNews(); loadFlash() })
</script>

<style scoped>
.news-page { max-width: 900px; margin: 0 auto; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h2 { margin: 0; font-size: 22px; color: var(--xm-text); letter-spacing: 1px; }
.category-bar { margin-bottom: 16px; }

.news-item {
  padding: 16px 0;
  border-bottom: 1px solid var(--xm-border-light);
  cursor: pointer;
  transition: all 0.25s;
  border-radius: var(--xm-radius-sm);
}
.news-item:hover { background: var(--xm-primary-bg); margin: 0 -12px; padding: 16px 12px; }
.news-title { font-size: 16px; font-weight: 500; margin-bottom: 6px; line-height: 1.5; color: var(--xm-text); }
.news-digest { font-size: 13px; color: var(--xm-text-secondary); margin-bottom: 8px; line-height: 1.6; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.news-meta { display: flex; align-items: center; gap: 12px; font-size: 12px; color: var(--xm-text-muted); }

.flash-timeline { position: relative; padding-left: 20px; }
.flash-item { display: flex; gap: 12px; padding: 12px 0; border-bottom: 1px solid var(--xm-border-light); position: relative; }
.flash-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--xm-primary-light); margin-top: 6px; flex-shrink: 0; box-shadow: 0 0 6px rgba(59,130,246,0.3); }
.flash-dot.important { background: var(--xm-danger); box-shadow: 0 0 6px rgba(239,68,68,0.3); }
.flash-content { flex: 1; }
.flash-time { font-size: 12px; color: var(--xm-text-muted); margin-bottom: 4px; display: flex; align-items: center; gap: 8px; }
.flash-text { font-size: 14px; line-height: 1.6; color: var(--xm-text); }
</style>
