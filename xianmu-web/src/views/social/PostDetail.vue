<template>
  <div v-loading="loading">
    <el-page-header @back="$router.back()" title="帖子详情" />
    <el-card style="margin-top:20px" v-if="post">
      <div style="line-height:1.8;margin-bottom:16px">{{ post.content }}</div>
      <div v-if="post.images" style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px">
        <el-image v-for="(img, i) in parseImages(post.images)" :key="i" :src="img" :preview-src-list="parseImages(post.images)" style="width:120px;height:120px;border-radius:4px" fit="cover" />
      </div>
      <div style="display:flex;align-items:center;justify-content:space-between">
        <div style="color:#909399;font-size:13px">
          浏览 {{ post.viewCount }} · 评论 {{ post.commentCount }} · 点赞 {{ post.likeCount }}
        </div>
        <el-button :type="liked ? 'danger' : 'default'" size="small" @click="toggleLike">
          {{ liked ? '已点赞' : '点赞' }}
        </el-button>
      </div>
    </el-card>
    <el-card style="margin-top:16px">
      <template #header>评论</template>
      <div v-for="c in nestedComments" :key="c.id" class="comment-item">
        <div class="comment-main">
          <div>{{ c.content }}</div>
          <div class="comment-actions">
            <span class="comment-time">{{ c.createdAt }}</span>
            <span class="action-btn" @click="toggleCommentLike(c)">{{ c.liked ? '已赞' : '赞' }} {{ c.likeCount || 0 }}</span>
            <span class="action-btn" @click="setReply(c)">回复</span>
          </div>
        </div>
        <div v-if="c.replies.length" class="replies-wrap">
          <div v-for="(r, ri) in (expandedComments.has(c.id) ? c.replies : c.replies.slice(0, 2))" :key="r.id" class="reply-item">
            <div>{{ r.content }}</div>
            <div class="comment-actions">
              <span class="comment-time">{{ r.createdAt }}</span>
              <span class="action-btn" @click="toggleCommentLike(r)">{{ r.liked ? '已赞' : '赞' }} {{ r.likeCount || 0 }}</span>
              <span class="action-btn" @click="setReply(r)">回复</span>
            </div>
          </div>
          <div v-if="c.replies.length > 2" class="expand-btn" @click="toggleExpand(c.id)">
            {{ expandedComments.has(c.id) ? '收起回复' : `展开${c.replies.length - 2}条回复` }}
          </div>
        </div>
      </div>
      <el-empty v-if="!nestedComments.length" description="暂无评论" />
      <div style="margin-top:16px">
        <div v-if="replyTo" class="reply-hint">
          回复 {{ replyTo.content.slice(0, 20) }}...
          <span class="action-btn" @click="cancelReply">取消</span>
        </div>
        <div style="display:flex;gap:8px">
          <el-input v-model="commentText" :placeholder="replyTo ? '写回复...' : '写评论...'" />
          <el-button type="primary" @click="handleComment">发送</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPostDetailApi, addCommentApi, getCommentsApi, likePostApi, unlikePostApi, likeCommentApi, unlikeCommentApi } from '@/api/social'

const route = useRoute()
const id = Number(route.params.id)
const loading = ref(false)
const post = ref<any>(null)
const comments = ref<any[]>([])
const commentText = ref('')
const liked = ref(false)
const replyTo = ref<any>(null)
const expandedComments = ref<Set<number>>(new Set())

const nestedComments = computed(() => {
  const topLevel = comments.value.filter(c => !c.parentId || c.parentId === 0)
  return topLevel.map(parent => ({
    ...parent,
    replies: comments.value.filter(c => c.parentId === parent.id)
  }))
})

async function loadComments() {
  const res: any = await getCommentsApi(id)
  comments.value = res.data || []
}

onMounted(async () => {
  loading.value = true
  try {
    const res: any = await getPostDetailApi(id)
    post.value = res.data
    await loadComments()
  } finally {
    loading.value = false
  }
})

async function handleComment() {
  if (!commentText.value.trim()) return
  const parentId = replyTo.value
    ? (replyTo.value.parentId && replyTo.value.parentId !== 0 ? replyTo.value.parentId : replyTo.value.id)
    : null
  await addCommentApi(id, { content: commentText.value, parentId })
  ElMessage.success('评论成功')
  commentText.value = ''
  replyTo.value = null
  loadComments()
}

async function toggleLike() {
  if (liked.value) {
    await unlikePostApi(id)
    post.value.likeCount--
  } else {
    await likePostApi(id)
    post.value.likeCount++
  }
  liked.value = !liked.value
}

async function toggleCommentLike(comment: any) {
  if (comment.liked) {
    await unlikeCommentApi(comment.id)
    comment.likeCount--
  } else {
    await likeCommentApi(comment.id)
    comment.likeCount++
  }
  comment.liked = !comment.liked
}

function setReply(comment: any) {
  replyTo.value = comment
  commentText.value = ''
}

function cancelReply() {
  replyTo.value = null
}

function toggleExpand(commentId: number) {
  if (expandedComments.value.has(commentId)) {
    expandedComments.value.delete(commentId)
  } else {
    expandedComments.value.add(commentId)
  }
}

function parseImages(images: any): string[] {
  if (!images) return []
  try { return typeof images === 'string' ? JSON.parse(images) : images } catch { return [] }
}
</script>

<style scoped>
.comment-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.comment-main { margin-bottom: 8px; }
.comment-actions { display: flex; gap: 12px; margin-top: 6px; font-size: 12px; color: #909399; }
.comment-time { color: #c0c4cc; }
.action-btn { cursor: pointer; color: #409eff; }
.action-btn:hover { color: #66b1ff; }
.replies-wrap { margin-left: 24px; margin-top: 8px; }
.reply-item { padding: 8px 12px; background: #f5f7fa; border-radius: 4px; margin-bottom: 6px; }
.expand-btn { color: #409eff; font-size: 12px; cursor: pointer; margin-top: 4px; }
.expand-btn:hover { color: #66b1ff; }
.reply-hint { background: #ecf5ff; padding: 8px 12px; border-radius: 4px; margin-bottom: 8px; font-size: 13px; color: #409eff; display: flex; justify-content: space-between; align-items: center; }
</style>
