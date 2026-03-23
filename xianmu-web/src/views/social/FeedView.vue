<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>社区动态</h3>
      <el-button type="primary" @click="showPublish = true">发帖</el-button>
    </div>
    <div v-for="post in posts" :key="post.id" class="post-card" @click="$router.push(`/social/post/${post.id}`)">
      <div class="post-content">{{ post.content }}</div>
      <div v-if="post.images" style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px">
        <el-image v-for="(img, i) in parseImages(post.images)" :key="i" :src="img" style="width:80px;height:80px;border-radius:4px" fit="cover" @click.stop />
      </div>
      <div class="post-meta">
        <span>浏览 {{ post.viewCount }}</span>
        <span>评论 {{ post.commentCount }}</span>
        <span class="like-btn" @click.stop="toggleLike(post)">{{ post.liked ? '已赞' : '点赞' }} {{ post.likeCount }}</span>
      </div>
    </div>
    <el-empty v-if="!posts.length" description="暂无动态" />
    <el-pagination v-model:current-page="page" :page-size="20" :total="total" layout="prev,pager,next" @current-change="load" style="margin-top:16px" />

    <el-dialog v-model="showPublish" title="发布帖子" width="500px">
      <el-input v-model="content" type="textarea" :rows="5" placeholder="分享你的投资心得..." />
      <el-upload list-type="picture-card" :auto-upload="false" :on-change="handleImageChange" :file-list="fileList" accept="image/*" style="margin-top:12px">
        <el-icon><Plus /></el-icon>
      </el-upload>
      <template #footer>
        <el-button @click="showPublish = false">取消</el-button>
        <el-button type="primary" @click="handlePublish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getPostListApi, publishPostApi, likePostApi, unlikePostApi } from '@/api/social'

const posts = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const showPublish = ref(false)
const content = ref('')
const fileList = ref<any[]>([])

async function load() {
  const res: any = await getPostListApi({ page: page.value, size: 20 })
  posts.value = res.data?.records || []
  total.value = res.data?.total || 0
}

function handleImageChange(file: any, files: any[]) {
  fileList.value = files
}

async function handlePublish() {
  if (!content.value.trim()) { ElMessage.warning('请输入内容'); return }
  const images = await Promise.all(fileList.value.map(f => {
    return new Promise<string>((resolve) => {
      const reader = new FileReader()
      reader.onload = (e) => resolve(e.target?.result as string)
      reader.readAsDataURL(f.raw)
    })
  }))
  await publishPostApi({ content: content.value, images: JSON.stringify(images) })
  ElMessage.success('发布成功')
  showPublish.value = false
  content.value = ''
  fileList.value = []
  load()
}

async function toggleLike(post: any) {
  if (post.liked) {
    await unlikePostApi(post.id)
    post.likeCount--
  } else {
    await likePostApi(post.id)
    post.likeCount++
  }
  post.liked = !post.liked
}

function parseImages(images: any): string[] {
  if (!images) return []
  try { return typeof images === 'string' ? JSON.parse(images) : images } catch { return [] }
}

onMounted(load)
</script>

<style scoped>
.post-card {
  padding: 16px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: box-shadow 0.2s;
}
.post-card:hover { box-shadow: 0 2px 12px rgba(0,0,0,0.1); }
.post-content { margin-bottom: 8px; line-height: 1.6; }
.post-meta { color: #909399; font-size: 13px; display: flex; gap: 16px; }
</style>
