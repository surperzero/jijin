<template>
  <div>
    <el-page-header @back="$router.back()" title="用户管理" />
    <el-card style="margin-top:20px">
      <div style="margin-bottom:16px;display:flex;gap:12px">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名/昵称/手机"
          clearable
          style="width:300px"
          @keyup.enter="loadUsers"
        />
        <el-button type="primary" @click="loadUsers">搜索</el-button>
      </div>
      <el-table :data="users" v-loading="loading" border size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="nickname" label="昵称" width="120" />
        <el-table-column prop="phone" label="手机" width="130" />
        <el-table-column prop="email" label="邮箱" width="180" />
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <el-popconfirm
              :title="row.role === 1 ? '确认取消管理员？' : '确认设为管理员？'"
              @confirm="handleRoleChange(row)"
            >
              <template #reference>
                <el-tag :type="row.role === 1 ? 'danger' : 'info'" style="cursor:pointer">
                  {{ row.role === 1 ? '管理员' : '普通用户' }}
                </el-tag>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              @change="(val: boolean) => handleStatusChange(row, val)"
              active-text="启用"
              inactive-text="禁用"
              inline-prompt
            />
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="注册时间" width="170" />
      </el-table>
      <el-pagination
        v-if="total > 0"
        style="margin-top:16px;justify-content:flex-end"
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="pageSize"
        v-model:current-page="currentPage"
        @current-change="loadUsers"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminUsersApi, updateUserStatusApi, updateUserRoleApi } from '@/api/admin'

const loading = ref(false)
const users = ref<any[]>([])
const keyword = ref('')
const currentPage = ref(1)
const pageSize = 20
const total = ref(0)

async function loadUsers() {
  loading.value = true
  try {
    const res: any = await getAdminUsersApi({ page: currentPage.value, size: pageSize, keyword: keyword.value || undefined })
    users.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function handleStatusChange(row: any, val: boolean) {
  const newStatus = val ? 1 : 0
  await updateUserStatusApi(row.id, newStatus)
  row.status = newStatus
  ElMessage.success(val ? '已启用' : '已禁用')
}

async function handleRoleChange(row: any) {
  const newRole = row.role === 1 ? 0 : 1
  await updateUserRoleApi(row.id, newRole)
  row.role = newRole
  ElMessage.success(newRole === 1 ? '已设为管理员' : '已取消管理员')
}

onMounted(() => loadUsers())
</script>
