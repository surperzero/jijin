<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { getCommentsApi, getPostListApi, publishPostApi } from '@/api/social'
import { formatDate } from '@/utils/format'

const posts = ref<any[]>([])
const selectedPost = ref<any | null>(null)
const comments = ref<any[]>([])
const draft = ref('')

async function loadPosts() {
  try {
    const response = await getPostListApi({ page: 1, size: 8 })
    posts.value = response.data?.records || []
    if (posts.value.length && !selectedPost.value) {
      await selectPost(posts.value[0])
    }
  } catch {
    posts.value = []
    comments.value = []
  }
}

async function selectPost(post: any) {
  selectedPost.value = post
  try {
    const response = await getCommentsApi(post.id)
    comments.value = response.data || []
  } catch {
    comments.value = []
  }
}

async function publish() {
  if (!draft.value.trim()) {
    ElMessage.warning('请输入动态内容')
    return
  }

  await publishPostApi({ content: draft.value.trim(), images: '', topicId: null, portfolioId: null })
  ElMessage.success('动态已发布')
  draft.value = ''
  await loadPosts()
}

onMounted(loadPosts)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          社区脉搏
        </p>
        <h1 class="page-title">
          用更清晰的层级读取社区里的有效信号。
        </h1>
        <p class="page-subtitle">
          把发布区和讨论区放在一起，方便边写边看，也更利于连续追踪讨论。
        </p>
      </div>
    </header>

    <section class="family-grid">
      <PanelSection
        title="发布动态"
        eyebrow="内容发布"
        subtitle="为市场观察、持仓观点和工作台更新提供更稳定的写作区域。"
      >
        <div class="field">
          <label>动态内容</label>
          <textarea
            v-model="draft"
            rows="6"
            placeholder="分享你的交易逻辑、市场观察或组合更新。"
          />
        </div>
        <div class="button-row">
          <button
            class="btn primary"
            @click="publish"
          >
            立即发布
          </button>
        </div>
      </PanelSection>

      <PanelSection
        title="社区动态"
        eyebrow="讨论流"
        subtitle="在不离开当前上下文的前提下，直接切换帖子并查看评论。"
      >
        <div class="chat-layout">
          <div class="session-list">
            <button
              v-for="post in posts"
              :key="post.id"
              class="goal-entry"
              :class="{ active: selectedPost?.id === post.id }"
              @click="selectPost(post)"
            >
              <div>
                <strong>{{ post.content }}</strong>
                <p class="muted">
                  {{ formatDate(post.createdAt) }}
                </p>
              </div>
            </button>
          </div>
          <div class="chat-column">
            <div
              v-if="selectedPost"
              class="empty-state"
            >
              <strong>{{ selectedPost.content }}</strong>
              <p
                class="muted"
                style="margin-top: 8px"
              >
                {{ selectedPost.commentCount || 0 }} 条评论 | {{ selectedPost.likeCount || 0 }} 次点赞
              </p>
            </div>
            <div class="message-stack">
              <article
                v-for="comment in comments"
                :key="comment.id"
                class="message-bubble"
              >
                <strong>用户 {{ comment.userId }}</strong>
                <p>{{ comment.content }}</p>
              </article>
              <div
                v-if="selectedPost && !comments.length"
                class="empty-state compact"
              >
                这条动态暂时还没有评论。
              </div>
            </div>
          </div>
        </div>
      </PanelSection>
    </section>
  </div>
</template>

<style scoped>
.family-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: 0.92fr 1.08fr;
}

.chat-layout {
  display: grid;
  gap: 16px;
  grid-template-columns: 260px 1fr;
}

.session-list,
.message-stack,
.chat-column {
  display: grid;
  gap: 12px;
}

.message-bubble {
  padding: 16px;
  border-radius: 18px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.56);
}

@media (max-width: 1080px) {
  .family-grid,
  .chat-layout {
    grid-template-columns: 1fr;
  }
}
</style>
