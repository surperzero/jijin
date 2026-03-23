<template>
  <div>
    <el-page-header @back="$router.back()" title="模拟交易" />
    <el-row :gutter="20" style="margin-top:20px;max-width:600px">
      <el-col :span="12">
        <el-card shadow="hover" class="trade-card" @click="$router.push('/trade/stock')">
          <div style="text-align:center;padding:30px 0">
            <div style="font-size:36px;margin-bottom:12px">&#128200;</div>
            <div style="font-size:18px;font-weight:bold">股票交易</div>
            <div style="color:#999;margin-top:8px">按股数买卖</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="trade-card" @click="$router.push('/trade/fund')">
          <div style="text-align:center;padding:30px 0">
            <div style="font-size:36px;margin-bottom:12px">&#128176;</div>
            <div style="font-size:18px;font-weight:bold">基金交易</div>
            <div style="color:#999;margin-top:8px">按金额申购 / 按份额赎回</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.trade-card { cursor: pointer; }
.trade-card:hover { border-color: #409eff; }
</style>
