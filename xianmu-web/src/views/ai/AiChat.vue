<template>
  <div class="ai-chat">
    <h3 style="margin-bottom:16px">AI 智能对话</h3>
    <div class="chat-container">
      <el-card class="sessions-card">
        <div class="sessions-header">
          <span>会话列表</span>
          <el-button size="small" @click="newSession">新建</el-button>
        </div>
        <div class="sessions-list">
          <div v-for="s in sessions" :key="s.id" :class="['session-item', {active: sessionId === s.id}]" @click="selectSession(s.id)">
            <div class="session-title">{{ s.title }}</div>
            <div class="session-time">{{ s.updatedAt }}</div>
          </div>
        </div>
      </el-card>
      <el-card class="chat-card">
        <div class="messages" ref="messagesRef">
          <div v-for="(msg, i) in messages" :key="i" :class="['msg', msg.role]">
            <div class="bubble">{{ msg.content }}</div>
          </div>
          <div v-if="!messages.length" style="text-align:center;color:#909399;padding:40px">
            你好！我是闲牧AI助手，可以帮你分析投资、解答疑问。
          </div>
        </div>
        <div class="input-area">
          <el-input v-model="input" placeholder="输入你的问题..." @keyup.enter="send" />
          <el-button type="primary" @click="send" :loading="loading">发送</el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, onMounted } from 'vue'
import { aiChatApi, getChatSessionsApi, getChatHistoryApi } from '@/api/ai'

const sessions = ref<any[]>([])
const messages = ref<{ role: string; content: string }[]>([])
const input = ref('')
const loading = ref(false)
const sessionId = ref<number | undefined>(undefined)
const messagesRef = ref<HTMLElement>()

onMounted(() => {
  loadSessions()
})

async function loadSessions() {
  const res: any = await getChatSessionsApi()
  sessions.value = res.data || []
}

async function selectSession(id: number) {
  sessionId.value = id
  const res: any = await getChatHistoryApi(id)
  messages.value = (res.data || []).map((m: any) => ({ role: m.role, content: m.content }))
  scrollBottom()
}

function newSession() {
  sessionId.value = undefined
  messages.value = []
}

async function send() {
  if (!input.value.trim() || loading.value) return
  const text = input.value
  input.value = ''
  messages.value.push({ role: 'user', content: text })
  scrollBottom()

  loading.value = true
  try {
    const res: any = await aiChatApi({ sessionId: sessionId.value, message: text })
    const data = res.data
    if (data.sessionId) sessionId.value = data.sessionId
    messages.value.push({ role: 'assistant', content: data.content })
    scrollBottom()
    loadSessions()
  } finally {
    loading.value = false
  }
}

function scrollBottom() {
  nextTick(() => {
    if (messagesRef.value) messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  })
}
</script>

<style scoped lang="scss">
.chat-container { display: flex; gap: 16px; height: calc(100vh - 200px); }
.sessions-card { width: 260px; display: flex; flex-direction: column; }
.sessions-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; font-weight: 500; }
.sessions-list { flex: 1; overflow-y: auto; }
.session-item {
  padding: 12px; border-radius: 8px; cursor: pointer; margin-bottom: 8px;
  &:hover { background: #f5f7fa; }
  &.active { background: #ecf5ff; }
}
.session-title { font-size: 14px; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.session-time { font-size: 12px; color: #909399; }
.chat-card { flex: 1; display: flex; flex-direction: column; }
.messages {
  flex: 1; overflow-y: auto; padding: 16px;
  .msg { margin-bottom: 16px; display: flex; }
  .msg.user { justify-content: flex-end; }
  .msg.assistant { justify-content: flex-start; }
  .bubble {
    max-width: 70%; padding: 12px 16px; border-radius: 12px; line-height: 1.6;
  }
  .user .bubble { background: #409eff; color: #fff; }
  .assistant .bubble { background: #f4f4f5; color: #303133; }
}
.input-area { display: flex; gap: 8px; padding: 16px; border-top: 1px solid #ebeef5; }
</style>
