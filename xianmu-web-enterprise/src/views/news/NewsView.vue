<script setup lang="ts">
import { onMounted, ref } from 'vue'
import PanelSection from '@/components/data/PanelSection.vue'
import { getFlashNewsApi, getNewsListApi } from '@/api/news'
import { formatDate } from '@/utils/format'

const flashItems = ref<any[]>([])
const newsItems = ref<any[]>([])

async function loadNews() {
  const [flashRes, newsRes] = await Promise.allSettled([
    getFlashNewsApi(),
    getNewsListApi({ page: 1, size: 10 }),
  ])

  flashItems.value = flashRes.status === 'fulfilled' ? flashRes.value.data || [] : []
  newsItems.value = newsRes.status === 'fulfilled' ? newsRes.value.data?.records || [] : []
}

onMounted(loadNews)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          资讯信号
        </p>
        <h1 class="page-title">
          把资讯页做成简报，不再是拥挤的列表。
        </h1>
        <p class="page-subtitle">
          快讯和长资讯分层排列，阅读节奏更像投研简报而不是信息垃圾桶。
        </p>
      </div>
    </header>

    <section class="family-grid">
      <PanelSection
        title="快讯流"
        eyebrow="即时信号"
        subtitle="短内容优先服务于即时判断，先帮你建立市场上下文。"
      >
        <div
          v-if="flashItems.length"
          class="list-stack"
        >
          <article
            v-for="item in flashItems"
            :key="item.id"
            class="story-row"
          >
            <strong>{{ item.title || item.content }}</strong>
            <span class="muted">{{ formatDate(item.createdAt) }}</span>
          </article>
        </div>
        <div
          v-else
          class="empty-state"
        >
          当前没有快讯数据。
        </div>
      </PanelSection>

      <PanelSection
        title="深度资讯"
        eyebrow="重点阅读"
        subtitle="把更值得花时间看的资讯整理成更适合扫描和判断的形式。"
      >
        <div
          v-if="newsItems.length"
          class="list-stack"
        >
          <article
            v-for="item in newsItems"
            :key="item.id"
            class="story-row story-large"
          >
            <strong>{{ item.title }}</strong>
            <p class="muted">
              {{ item.summary || item.content || '暂无摘要内容。' }}
            </p>
            <span class="muted">{{ item.source || '资讯源' }} | {{ formatDate(item.createdAt) }}</span>
          </article>
        </div>
        <div
          v-else
          class="empty-state"
        >
          暂无资讯内容。
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.family-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: 0.85fr 1.15fr;
}

.story-large {
  gap: 10px;
}

@media (max-width: 960px) {
  .family-grid {
    grid-template-columns: 1fr;
  }
}
</style>
