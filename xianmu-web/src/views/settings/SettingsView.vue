<template>
  <div>
    <h3 style="margin-bottom:16px">个人设置</h3>
    <el-card style="max-width:600px">
      <el-form :model="profile" label-width="80px" v-loading="loading">
        <el-form-item label="用户名">
          <el-input :value="profile.username" disabled />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="profile.nickname" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="profile.email" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="profile.gender">
            <el-radio :value="0">未知</el-radio>
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSave">保存</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfileApi, updateProfileApi } from '@/api/user'

const loading = ref(false)
const profile = reactive({ username: '', nickname: '', email: '', gender: 0 })

onMounted(async () => {
  loading.value = true
  try {
    const res: any = await getProfileApi()
    Object.assign(profile, res.data)
  } finally { loading.value = false }
})

async function handleSave() {
  await updateProfileApi({ nickname: profile.nickname, email: profile.email, gender: profile.gender })
  ElMessage.success('保存成功')
}
</script>
