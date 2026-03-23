<template>
  <div>
    <h3 style="margin-bottom:16px">交易记录</h3>
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="股票" name="stock" />
      <el-tab-pane label="基金" name="fund" />
    </el-tabs>
    <el-table :data="orders" v-loading="loading">
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column prop="code" label="代码" width="100" />
      <el-table-column prop="name" label="名称" width="120" />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="row.type === 2 ? 'warning' : 'primary'" size="small">
            {{ row.type === 2 ? '股票' : '基金' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="方向" width="80">
        <template #default="{ row }">
          <el-tag :type="row.direction === 1 ? 'danger' : 'success'" size="small">
            {{ row.direction === 1 ? '买入' : '卖出' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="price" label="价格" width="100" />
      <el-table-column prop="quantity" label="数量" width="100" />
      <el-table-column prop="amount" label="金额" width="120" />
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.status === 1" type="warning" size="small">待确认</el-tag>
          <el-tag v-else-if="row.status === 2" type="success" size="small">已成交</el-tag>
          <el-tag v-else type="info" size="small">已撤单</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="settleDate" label="结算日" width="110" />
      <el-table-column prop="createdAt" label="时间" />
      <el-table-column label="操作" width="80">
        <template #default="{ row }">
          <el-button v-if="row.status === 1 && row.type === 1" type="danger" size="small" link @click="handleCancel(row.id)">
            撤单
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page" :page-size="20" :total="total" layout="prev,pager,next" @current-change="load" style="margin-top:16px" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getStockOrdersApi, getFundOrdersApi, getOrderListApi, cancelFundOrderApi } from '@/api/trade'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const orders = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const activeTab = ref('all')

function handleTabChange() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    let res: any
    if (activeTab.value === 'stock') {
      res = await getStockOrdersApi({ page: page.value, size: 20 })
    } else if (activeTab.value === 'fund') {
      res = await getFundOrdersApi({ page: page.value, size: 20 })
    } else {
      res = await getOrderListApi({ page: page.value, size: 20 })
    }
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function handleCancel(id: number) {
  await cancelFundOrderApi(id)
  ElMessage.success('撤单成功')
  load()
}
</script>
