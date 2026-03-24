<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { aiChatApi, diagnosePortfolioApi, getAiQuotaApi, getChatHistoryApi, getChatSessionsApi } from '@/api/ai'
import { getPortfolioListApi } from '@/api/trade'
import { formatDate } from '@/utils/format'

const quota = ref<any | null>(null)
const portfolios = ref<any[]>([])
const sessions = ref<any[]>([])
const messages = ref<any[]>([])
const selectedSessionId = ref<number | null>(null)
const selectedPortfolioId = ref<number | null>(null)
const prompt = ref('')
const latestReport = ref<any | null>(null)
const busy = ref(false)

async function loadWorkspace() {
  const [quotaRes, sessionRes, portfolioRes] = await Promise.allSettled([
    getAiQuotaApi(),
    getChatSessionsApi(),
    getPortfolioListApi(),
  ])

  quota.value = quotaRes.status === 'fulfilled' ? quotaRes.value.data : null
  sessions.value = sessionRes.status === 'fulfilled' ? sessionRes.value.data || [] : []
  portfolios.value = portfolioRes.status === 'fulfilled' ? portfolioRes.value.data || [] : []
  selectedPortfolioId.value = portfolios.value[0]?.id ?? null
}

async function openSession(id: number) {
  selectedSessionId.value = id
  try {
    const response = await getChatHistoryApi(id)
    messages.value = response.data || []
  } catch {
    messages.value = []
  }
}

async function sendPrompt() {
  const message = prompt.value.trim()
  if (!message) {
    ElMessage.warning('请输入提问内容')
    return
  }

  busy.value = true
  try {
    const response = await aiChatApi({ sessionId: selectedSessionId.value ?? undefined, message })
    ElMessage.success('AI 回复已返回')
    prompt.value = ''
    await loadWorkspace()
    if (response.data?.sessionId) {
      await openSession(response.data.sessionId)
    } else if (selectedSessionId.value) {
      await openSession(selectedSessionId.value)
    }
  } finally {
    busy.value = false
  }
}

async function diagnoseSelected() {
  if (!selectedPortfolioId.value) {
    ElMessage.warning('请先选择一个组合')
    return
  }
  busy.value = true
  try {
    const response = await diagnosePortfolioApi(selectedPortfolioId.value)
    latestReport.value = response.data
    ElMessage.success('诊断完成')
  } finally {
    busy.value = false
  }
}

onMounted(loadWorkspace)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          AI 投研台
        </p>
        <h1 class="page-title">
          把诊断和对话放在同一个投研工作台里。
        </h1>
        <p class="page-subtitle">
          新的 AI 页面不是两个分离的小工具，而是围绕分析和追问形成一套连续工作流。
        </p>
      </div>
    </header>

    <section class="stat-grid">
      <article class="surface family-stat">
        <p class="page-eyebrow">
          剩余额度
        </p>
        <strong>{{ quota ? Math.max((quota.totalQuota || 0) - (quota.usedQuota || 0), 0) : '--' }}</strong>
        <span class="muted">已使用 {{ quota?.usedQuota || 0 }} / {{ quota?.totalQuota || 0 }}</span>
      </article>
      <article class="surface family-stat">
        <p class="page-eyebrow">
          对话会话
        </p>
        <strong>{{ sessions.length }}</strong>
        <span class="muted">已保存的 AI 会话</span>
      </article>
      <article class="surface family-stat">
        <p class="page-eyebrow">
          可诊断组合
        </p>
        <strong>{{ portfolios.length }}</strong>
        <span class="muted">已接入的组合数量</span>
      </article>
    </section>

    <section class="family-grid">
      <PanelSection
        title="组合诊断"
        eyebrow="组合智能"
        subtitle="选择一个组合即可直接发起诊断，不用离开当前工作区。"
      >
        <div class="field">
          <label>选择组合</label>
          <select v-model="selectedPortfolioId">
            <option
              v-for="portfolio in portfolios"
              :key="portfolio.id"
              :value="portfolio.id"
            >
              {{ portfolio.name }}
            </option>
          </select>
        </div>
        <div class="button-row">
          <button
            class="btn primary"
            :disabled="busy"
            @click="diagnoseSelected"
          >
            开始诊断
          </button>
        </div>
        <div
          v-if="latestReport"
          class="empty-state"
        >
          <strong>{{ latestReport.title }}</strong>
          <p
            class="muted"
            style="margin-top: 8px"
          >
            {{ latestReport.content }}
          </p>
        </div>
      </PanelSection>

      <PanelSection
        title="对话区"
        eyebrow="多轮问答"
        subtitle="支持历史会话切换和连续追问，形成更像投研助手的体验。"
      >
        <div class="chat-layout">
          <div class="session-list">
            <button
              v-for="session in sessions"
              :key="session.id"
              class="goal-entry"
              :class="{ active: selectedSessionId === session.id }"
              @click="openSession(session.id)"
            >
              <div>
                <strong>{{ session.title || '未命名会话' }}</strong>
                <p class="muted">
                  {{ formatDate(session.updatedAt || session.createdAt) }}
                </p>
              </div>
            </button>
          </div>
          <div class="chat-column">
            <div class="message-stack">
              <article
                v-for="message in messages"
                :key="message.id"
                class="message-bubble"
                :class="message.role"
              >
                <strong>{{ message.role === 'assistant' ? 'AI 助手' : '我' }}</strong>
                <p>{{ message.content }}</p>
              </article>
              <div
                v-if="!messages.length"
                class="empty-state compact"
              >
                请选择一个会话，或者直接发送新的问题。
              </div>
            </div>
            <div class="field">
              <label>提问内容</label>
              <textarea
                v-model="prompt"
                rows="4"
                placeholder="可以让 AI 评估仓位、分析风险，或给出场景推演建议。"
              />
            </div>
            <div class="button-row">
              <button
                class="btn primary"
                :disabled="busy || !prompt.trim()"
                @click="sendPrompt"
              >
                发送提问
              </button>
            </div>
          </div>
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.family-stat {
  padding: 20px;
  display: grid;
  gap: 10px;
}

.family-stat strong {
  font-family: var(--font-display);
  font-size: 2rem;
}

.family-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: 0.88fr 1.12fr;
}

.chat-layout {
  display: grid;
  gap: 16px;
  grid-template-columns: 240px 1fr;
}

.session-list,
.message-stack {
  display: grid;
  gap: 12px;
}

.chat-column {
  display: grid;
  gap: 14px;
}

.message-bubble {
  padding: 16px;
  border-radius: 18px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.58);
}

.message-bubble.assistant {
  background: rgba(15, 118, 110, 0.08);
}

@media (max-width: 1080px) {
  .family-grid,
  .chat-layout {
    grid-template-columns: 1fr;
  }
}
</style>
