<template>
  <div>
    <h3 style="margin-bottom:16px">家庭空间</h3>

    <!-- 空状态：未加入家庭 -->
    <el-card v-if="!family">
      <el-empty description="你还没有加入家庭">
        <div style="display:flex;gap:12px">
          <el-button type="primary" @click="showCreate = true">创建家庭</el-button>
          <el-button @click="showJoin = true">加入家庭</el-button>
        </div>
      </el-empty>
    </el-card>

    <!-- 已加入家庭 -->
    <template v-else>
      <!-- 家庭信息卡片 -->
      <el-card>
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span>家庭信息</span>
            <el-button v-if="!isAdmin" type="danger" link @click="handleLeave">退出家庭</el-button>
          </div>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="家庭名称">{{ family.name }}</el-descriptions-item>
          <el-descriptions-item label="邀请码">{{ family.inviteCode }}</el-descriptions-item>
          <el-descriptions-item label="成员数">{{ family.memberCount }}</el-descriptions-item>
          <el-descriptions-item label="家庭余额">
            <span style="color:#409EFF;font-weight:bold">{{ (family.balance ?? 0).toFixed(2) }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="家庭总资产">{{ familyTotalAmount.toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="家庭总收益">
            <span :style="{ color: familyTotalProfit >= 0 ? '#67C23A' : '#F56C6C' }">
              {{ familyTotalProfit >= 0 ? '+' : '' }}{{ familyTotalProfit.toFixed(2) }}
            </span>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 成员管理卡片 -->
      <el-card style="margin-top:16px">
        <template #header>成员管理</template>
        <el-table :data="members" stripe>
          <el-table-column prop="userId" label="用户ID" width="100" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column label="角色" width="120">
            <template #default="{ row }">
              <el-tag v-if="row.role === 1" type="danger">管理员</el-tag>
              <el-tag v-else-if="row.role === 2" type="primary">普通成员</el-tag>
              <el-tag v-else type="info">只读成员</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="joinedAt" label="加入时间" width="180" />
          <el-table-column v-if="isAdmin" label="操作" width="180">
            <template #default="{ row }">
              <template v-if="row.userId !== currentUserId">
                <el-dropdown trigger="click" @command="(cmd: number) => handleSetRole(row, cmd)">
                  <el-button link type="primary">调整角色</el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item :command="1">管理员</el-dropdown-item>
                      <el-dropdown-item :command="2">普通成员</el-dropdown-item>
                      <el-dropdown-item :command="3">只读成员</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
                <el-button link type="danger" @click="handleRemoveMember(row)">移除</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 家庭组合卡片 -->
      <el-card style="margin-top:16px">
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span>家庭组合</span>
            <div v-if="isAdmin" style="display:flex;gap:8px">
              <el-button type="primary" size="small" @click="showCreatePortfolio = true">创建家庭组合</el-button>
            </div>
          </div>
        </template>
        <el-table v-if="portfolios.length" :data="portfolios" stripe>
          <el-table-column prop="name" label="组合名称" />
          <el-table-column label="总资产" width="140">
            <template #default="{ row }">{{ (row.totalAmount ?? 0).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="总收益" width="140">
            <template #default="{ row }">
              <span :style="{ color: (row.totalProfit ?? 0) >= 0 ? '#67C23A' : '#F56C6C' }">
                {{ (row.totalProfit ?? 0) >= 0 ? '+' : '' }}{{ (row.totalProfit ?? 0).toFixed(2) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="收益率" width="120">
            <template #default="{ row }">
              <span :style="{ color: (row.profitRate ?? 0) >= 0 ? '#67C23A' : '#F56C6C' }">
                {{ ((row.profitRate ?? 0) * 100).toFixed(2) }}%
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="360">
            <template #default="{ row }">
              <el-button link type="primary" @click="$router.push(`/portfolio/${row.id}`)">查看</el-button>
              <el-button link type="info" @click="openOrderHistory(row)">交易记录</el-button>
              <template v-if="isAdmin">
                <el-button link type="primary" @click="openTradeDialog(row)">交易</el-button>
                <el-button link type="success" @click="openAddPositionDialog(row)">添加持仓</el-button>
                <el-button link type="warning" @click="openEditPortfolio(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeletePortfolio(row)">删除</el-button>
              </template>
              <template v-else-if="canOperate">
                <el-button link type="primary" @click="openApprovalTradeDialog(row)">申请交易</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无家庭组合" />
      </el-card>

      <!-- 出资卡片 -->
      <el-card style="margin-top:16px">
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span>出资管理</span>
            <div style="display:flex;gap:8px">
              <el-button v-if="canOperate" type="primary" size="small" @click="showContribute = true">出资</el-button>
              <el-button v-if="isAdmin" type="warning" size="small" @click="showWithdraw = true">提取</el-button>
            </div>
          </div>
        </template>
        <el-table v-if="contributions.length" :data="contributions" stripe>
          <el-table-column prop="userId" label="用户ID" width="100" />
          <el-table-column label="金额" width="140">
            <template #default="{ row }">{{ row.amount.toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.type === 1" type="success">转入</el-tag>
              <el-tag v-else type="warning">转出</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="时间" width="180" />
        </el-table>
        <el-empty v-else description="暂无出资记录" />
      </el-card>

      <!-- 审批列表卡片 -->
      <el-card style="margin-top:16px">
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span>审批列表</span>
            <el-button v-if="canOperate" type="primary" size="small" @click="showApprovalDialog = true">发起审批</el-button>
          </div>
        </template>
        <el-table v-if="approvals.length" :data="approvals" stripe>
          <el-table-column prop="applicantId" label="申请人" width="100" />
          <el-table-column label="类型" width="120">
            <template #default="{ row }">
              {{ typeMap[row.type] || '未知' }}
            </template>
          </el-table-column>
          <el-table-column prop="detail" label="详情" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.status === 0" type="warning">待审批</el-tag>
              <el-tag v-else-if="row.status === 1" type="success">已通过</el-tag>
              <el-tag v-else type="danger">已拒绝</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="180" />
          <el-table-column v-if="isAdmin" label="操作" width="160">
            <template #default="{ row }">
              <template v-if="row.status === 0">
                <el-button link type="success" @click="handleApproval(row, 1)">通过</el-button>
                <el-button link type="danger" @click="handleApproval(row, 2)">拒绝</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无审批" />
      </el-card>
    </template>

    <!-- 创建家庭弹窗 -->
    <el-dialog v-model="showCreate" title="创建家庭" width="400px">
      <el-input v-model="familyName" placeholder="家庭名称" />
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>

    <!-- 加入家庭弹窗 -->
    <el-dialog v-model="showJoin" title="申请加入家庭" width="400px">
      <el-input v-model="inviteCode" placeholder="输入邀请码" />
      <template #footer>
        <el-button @click="showJoin = false">取消</el-button>
        <el-button type="primary" @click="handleJoin">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 创建家庭组合弹窗 -->
    <el-dialog v-model="showCreatePortfolio" title="创建家庭组合" width="480px">
      <el-form label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="portfolioForm.name" placeholder="请输入组合名称" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="portfolioForm.type">
            <el-radio :value="1">基金组合</el-radio>
            <el-radio :value="2">股票组合</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="portfolioForm.description" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
        <el-form-item label="初始资金">
          <el-input-number v-model="portfolioForm.initialAmount" :min="0" :step="10000" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreatePortfolio = false">取消</el-button>
        <el-button type="primary" @click="handleCreatePortfolio">创建</el-button>
      </template>
    </el-dialog>

    <!-- 编辑家庭组合弹窗 -->
    <el-dialog v-model="showEditPortfolio" title="编辑家庭组合" width="480px">
      <el-form label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="editPortfolioForm.name" placeholder="组合名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editPortfolioForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="可见性">
          <el-radio-group v-model="editPortfolioForm.visibility">
            <el-radio :value="1">公开</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditPortfolio = false">取消</el-button>
        <el-button type="primary" @click="handleEditPortfolio">保存</el-button>
      </template>
    </el-dialog>

    <!-- 出资弹窗 -->
    <el-dialog v-model="showContribute" title="出资" width="400px">
      <el-input-number v-model="contributeAmount" :min="1" :step="1000" style="width:100%" placeholder="出资金额" />
      <template #footer>
        <el-button @click="showContribute = false">取消</el-button>
        <el-button type="primary" @click="handleContribute">确认出资</el-button>
      </template>
    </el-dialog>

    <!-- 提取弹窗 -->
    <el-dialog v-model="showWithdraw" title="提取资金" width="400px">
      <el-input-number v-model="withdrawAmount" :min="1" :step="1000" style="width:100%" placeholder="提取金额" />
      <template #footer>
        <el-button @click="showWithdraw = false">取消</el-button>
        <el-button type="primary" @click="handleWithdraw">确认提取</el-button>
      </template>
    </el-dialog>

    <!-- 家庭交易弹窗（管理员直接交易） -->
    <el-dialog v-model="showTradeDialog" title="家庭组合交易" width="520px">
      <el-form label-width="80px">
        <el-form-item label="组合">
          <el-input :model-value="tradeForm.portfolioName" disabled />
        </el-form-item>
        <el-form-item label="搜索">
          <el-autocomplete
            v-model="tradeSearchKeyword"
            :fetch-suggestions="handleTradeSearch"
            placeholder="输入代码或名称搜索"
            @select="handleTradeSelect"
            style="width:100%"
            :debounce="300"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="已选" v-if="tradeForm.code">
          <span style="font-weight:bold">{{ tradeForm.code }} — {{ tradeForm.name }}</span>
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="tradeForm.type">
            <el-radio :value="1">基金</el-radio>
            <el-radio :value="2">股票</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="方向">
          <el-radio-group v-model="tradeForm.direction">
            <el-radio :value="1">买入</el-radio>
            <el-radio :value="2">卖出</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="tradeForm.quantity" :min="1" style="width:100%" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="tradeForm.price" :min="0.01" :step="0.01" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="金额">
          <el-input-number v-model="tradeForm.amount" :min="0" :step="100" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="结算" v-if="tradeForm.type === 1">
          <el-radio-group v-model="tradeForm.settleDays">
            <el-radio :value="1">T+1（普通基金）</el-radio>
            <el-radio :value="2">T+2（QDII/境外基金）</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showTradeDialog = false">取消</el-button>
        <el-button type="primary" @click="handleFamilyTrade">确认交易</el-button>
      </template>
    </el-dialog>

    <!-- 交易记录弹窗 -->
    <el-dialog v-model="showOrderHistory" :title="`交易记录 - ${orderHistoryPortfolioName}`" width="800px">
      <el-table :data="orderHistoryData" v-loading="orderHistoryLoading" stripe>
        <el-table-column prop="orderNo" label="订单号" width="180" show-overflow-tooltip />
        <el-table-column prop="code" label="代码" width="90" />
        <el-table-column prop="name" label="名称" width="100" />
        <el-table-column label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.type === 2 ? 'warning' : 'primary'" size="small">
              {{ row.type === 2 ? '股票' : '基金' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="方向" width="70">
          <template #default="{ row }">
            <el-tag :type="row.direction === 1 ? 'danger' : 'success'" size="small">
              {{ row.direction === 1 ? '买入' : '卖出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="price" label="价格" width="90" />
        <el-table-column prop="quantity" label="数量" width="90" />
        <el-table-column prop="amount" label="金额" width="100" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.status === 1" type="warning" size="small">待确认</el-tag>
            <el-tag v-else-if="row.status === 2" type="success" size="small">已成交</el-tag>
            <el-tag v-else type="info" size="small">已撤单</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="160" />
      </el-table>
      <el-pagination
        v-if="orderHistoryTotal > 20"
        v-model:current-page="orderHistoryPage"
        :page-size="20"
        :total="orderHistoryTotal"
        layout="prev,pager,next"
        @current-change="loadOrderHistory"
        style="margin-top:16px"
      />
    </el-dialog>

    <!-- 添加持仓弹窗（管理员直接添加，不走T+1） -->
    <el-dialog v-model="showAddPosition" title="添加持仓" width="520px">
      <el-form label-width="80px">
        <el-form-item label="组合">
          <el-input :model-value="addPositionForm.portfolioName" disabled />
        </el-form-item>
        <el-form-item label="搜索">
          <el-autocomplete
            v-model="addPositionSearchKeyword"
            :fetch-suggestions="handleAddPositionSearch"
            placeholder="输入代码或名称搜索"
            @select="handleAddPositionSelect"
            style="width:100%"
            :debounce="300"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="已选" v-if="addPositionForm.code">
          <span style="font-weight:bold">{{ addPositionForm.code }} — {{ addPositionForm.name }}</span>
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="addPositionForm.assetType">
            <el-radio :value="1">基金</el-radio>
            <el-radio :value="2">股票</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="addPositionForm.quantity" :min="0.01" :step="100" style="width:100%" />
        </el-form-item>
        <el-form-item label="成本价">
          <el-input-number v-model="addPositionForm.price" :min="0.01" :step="0.01" :precision="4" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddPosition = false">取消</el-button>
        <el-button type="primary" @click="handleAddPosition">确认添加</el-button>
      </template>
    </el-dialog>

    <!-- 发起审批弹窗（普通成员申请交易） -->
    <el-dialog v-model="showApprovalDialog" title="发起审批" width="520px">
      <el-form label-width="80px">
        <el-form-item label="审批类型">
          <el-select v-model="approvalForm.type" placeholder="请选择审批类型" style="width:100%">
            <el-option :value="1" label="买入审批" />
            <el-option :value="2" label="卖出审批" />
            <el-option :value="3" label="大额操作" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联组合">
          <el-select v-model="approvalForm.targetPortfolioId" placeholder="选择关联组合" clearable style="width:100%">
            <el-option v-for="p in portfolios" :key="p.id" :value="p.id" :label="p.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="搜索">
          <el-autocomplete
            v-model="approvalSearchKeyword"
            :fetch-suggestions="handleApprovalSearch"
            placeholder="输入代码或名称搜索"
            @select="handleApprovalSelect"
            style="width:100%"
            :debounce="300"
          >
            <template #default="{ item }">
              <span>{{ item.code }} - {{ item.name }}</span>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="已选" v-if="approvalForm.code">
          <span style="font-weight:bold">{{ approvalForm.code }} — {{ approvalForm.tradeName }}</span>
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="approvalForm.tradeType">
            <el-radio :value="1">基金</el-radio>
            <el-radio :value="2">股票</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="方向">
          <el-radio-group v-model="approvalForm.direction">
            <el-radio :value="1">买入</el-radio>
            <el-radio :value="2">卖出</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="approvalForm.quantity" :min="1" style="width:100%" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="approvalForm.price" :min="0.01" :step="0.01" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="金额">
          <el-input-number v-model="approvalForm.amount" :min="0" :step="100" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="approvalForm.remark" type="textarea" :rows="2" placeholder="补充说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showApprovalDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitApproval">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import {
  createFamilyApi, joinFamilyApi, getMyFamilyApi, getMembersApi,
  getApprovalListApi, handleApprovalApi, setMemberRoleApi, removeMemberApi,
  createApprovalApi, getFamilyPortfoliosApi,
  createFamilyPortfolioApi, updateFamilyPortfolioApi, deleteFamilyPortfolioApi,
  contributeApi, withdrawApi, getContributionsApi, familyTradeApi, addFamilyPositionApi,
  getFamilyPortfolioOrdersApi
} from '@/api/family'
import { searchMarketApi } from '@/api/market'

const userStore = useUserStore()
const currentUserId = ref<number>(Number(userStore.userInfo?.userId) || 0)

const family = ref<any>(null)
const members = ref<any[]>([])
const approvals = ref<any[]>([])
const portfolios = ref<any[]>([])
const contributions = ref<any[]>([])
const isAdmin = ref(false)

const showCreate = ref(false)
const showJoin = ref(false)
const showApprovalDialog = ref(false)
const showCreatePortfolio = ref(false)
const showEditPortfolio = ref(false)
const showContribute = ref(false)
const showWithdraw = ref(false)
const showTradeDialog = ref(false)
const showAddPosition = ref(false)
const showOrderHistory = ref(false)

const familyName = ref('')
const inviteCode = ref('')
const contributeAmount = ref(10000)
const withdrawAmount = ref(10000)
const tradeSearchKeyword = ref('')
const approvalSearchKeyword = ref('')
const addPositionSearchKeyword = ref('')

const orderHistoryData = ref<any[]>([])
const orderHistoryTotal = ref(0)
const orderHistoryPage = ref(1)
const orderHistoryPortfolioId = ref(0)
const orderHistoryPortfolioName = ref('')
const orderHistoryLoading = ref(false)

const portfolioForm = ref({ name: '', description: '', type: 1, initialAmount: 100000 })
const editPortfolioForm = ref({ id: 0, name: '', description: '', visibility: 1 })
const tradeForm = ref({
  portfolioId: 0, portfolioName: '', code: '', name: '', type: 2,
  direction: 1, quantity: 100, price: 10, amount: 1000, settleDays: 1
})
const approvalForm = ref({
  type: 1 as number | null, targetPortfolioId: null as number | null,
  code: '', tradeName: '', tradeType: 2, direction: 1,
  quantity: 100, price: 10, amount: 1000, remark: ''
})
const addPositionForm = ref({
  portfolioId: 0, portfolioName: '', code: '', name: '',
  assetType: 2, quantity: 100, price: 10
})

const canOperate = computed(() => {
  const me = members.value.find((m: any) => m.userId === currentUserId.value)
  return me && me.role !== 3
})

const familyTotalAmount = computed(() => {
  return portfolios.value.reduce((sum: number, p: any) => sum + (p.totalAmount ?? 0), 0)
})

const familyTotalProfit = computed(() => {
  return portfolios.value.reduce((sum: number, p: any) => sum + (p.totalProfit ?? 0), 0)
})

const typeMap: Record<number, string> = {
  1: '买入审批',
  2: '卖出审批',
  3: '大额操作',
  4: '加入申请'
}

onMounted(() => { loadMyFamily() })

async function loadMyFamily() {
  const res: any = await getMyFamilyApi()
  if (res.data) {
    family.value = res.data
    await Promise.all([loadMembers(), loadApprovals(), loadPortfolios(), loadContributions()])
    checkIsAdmin()
  }
}

async function loadMembers() {
  const res: any = await getMembersApi(family.value.id)
  members.value = res.data || []
}

async function loadApprovals() {
  const res: any = await getApprovalListApi(family.value.id)
  approvals.value = res.data || []
}

async function loadPortfolios() {
  if (!family.value) return
  const res = await getFamilyPortfoliosApi(family.value.id)
  portfolios.value = res.data || []
}

async function loadContributions() {
  if (!family.value) return
  const res: any = await getContributionsApi(family.value.id)
  contributions.value = res.data || []
}

function checkIsAdmin() {
  const me = members.value.find((m: any) => m.userId === currentUserId.value)
  isAdmin.value = me?.role === 1
}

async function handleCreate() {
  if (!familyName.value) return
  await createFamilyApi({ name: familyName.value })
  showCreate.value = false
  familyName.value = ''
  ElMessage.success('创建成功')
  loadMyFamily()
}

async function handleJoin() {
  if (!inviteCode.value) return
  await joinFamilyApi(inviteCode.value)
  showJoin.value = false
  inviteCode.value = ''
  ElMessage.success('申请已提交，等待管理员审批')
}

async function handleSetRole(member: any, role: number) {
  await setMemberRoleApi(family.value.id, member.userId, role)
  ElMessage.success('角色已更新')
  loadMembers()
}

async function handleRemoveMember(member: any) {
  await ElMessageBox.confirm('确认移除该成员？', '提示', { type: 'warning' })
  await removeMemberApi(family.value.id, member.userId)
  ElMessage.success('已移除')
  loadMembers()
}

async function handleApproval(approval: any, status: number) {
  await handleApprovalApi(approval.id, status)
  ElMessage.success(status === 1 ? '已通过' : '已拒绝')
  loadApprovals()
  if (approval.type === 4 && status === 1) loadMembers()
  if ((approval.type === 1 || approval.type === 2) && status === 1) loadPortfolios()
}

async function handleLeave() {
  await ElMessageBox.confirm('确认退出家庭？', '提示', { type: 'warning' })
  await removeMemberApi(family.value.id, currentUserId.value)
  family.value = null
  members.value = []
  approvals.value = []
  portfolios.value = []
  contributions.value = []
  ElMessage.success('已退出家庭')
}

// ========== 家庭组合 CRUD ==========

async function handleCreatePortfolio() {
  if (!portfolioForm.value.name) {
    ElMessage.warning('请输入组合名称')
    return
  }
  await createFamilyPortfolioApi(family.value.id, portfolioForm.value)
  showCreatePortfolio.value = false
  portfolioForm.value = { name: '', description: '', type: 1, initialAmount: 100000 }
  ElMessage.success('家庭组合创建成功')
  loadPortfolios()
}

function openEditPortfolio(row: any) {
  editPortfolioForm.value = { id: row.id, name: row.name, description: row.description || '', visibility: 1 }
  showEditPortfolio.value = true
}

async function handleEditPortfolio() {
  await updateFamilyPortfolioApi(family.value.id, editPortfolioForm.value.id, {
    name: editPortfolioForm.value.name,
    description: editPortfolioForm.value.description,
    visibility: editPortfolioForm.value.visibility
  })
  showEditPortfolio.value = false
  ElMessage.success('已更新')
  loadPortfolios()
}

async function handleDeletePortfolio(row: any) {
  await ElMessageBox.confirm('确认删除该家庭组合？', '提示', { type: 'warning' })
  await deleteFamilyPortfolioApi(family.value.id, row.id)
  ElMessage.success('已删除')
  loadPortfolios()
}

// ========== 出资 ==========

async function handleContribute() {
  if (contributeAmount.value <= 0) return
  await contributeApi(family.value.id, contributeAmount.value)
  showContribute.value = false
  ElMessage.success('出资成功')
  loadMyFamily()
}

async function handleWithdraw() {
  if (withdrawAmount.value <= 0) return
  await withdrawApi(family.value.id, withdrawAmount.value)
  showWithdraw.value = false
  ElMessage.success('提取成功')
  loadMyFamily()
}

// ========== 家庭交易 ==========

async function handleTradeSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) { cb([]); return }
  try {
    const res: any = await searchMarketApi(queryString)
    const suggestions: any[] = []
    const stocks = res.data?.stocks || []
    const funds = res.data?.funds || []
    stocks.forEach((s: any) => suggestions.push({
      value: `${s.stockCode} - ${s.stockName}`,
      code: s.stockCode, name: s.stockName, price: s.currentPrice, assetType: 2
    }))
    funds.forEach((f: any) => suggestions.push({
      value: `${f.fundCode} - ${f.fundName}`,
      code: f.fundCode, name: f.fundName, price: f.nav, assetType: 1
    }))
    cb(suggestions)
  } catch { cb([]) }
}

function handleTradeSelect(item: any) {
  tradeForm.value.code = item.code
  tradeForm.value.name = item.name
  tradeForm.value.type = item.assetType
  if (item.price) tradeForm.value.price = Number(item.price)
}

async function handleApprovalSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) { cb([]); return }
  try {
    const res: any = await searchMarketApi(queryString)
    const suggestions: any[] = []
    const stocks = res.data?.stocks || []
    const funds = res.data?.funds || []
    stocks.forEach((s: any) => suggestions.push({
      value: `${s.stockCode} - ${s.stockName}`,
      code: s.stockCode, name: s.stockName, price: s.currentPrice, assetType: 2
    }))
    funds.forEach((f: any) => suggestions.push({
      value: `${f.fundCode} - ${f.fundName}`,
      code: f.fundCode, name: f.fundName, price: f.nav, assetType: 1
    }))
    cb(suggestions)
  } catch { cb([]) }
}

function handleApprovalSelect(item: any) {
  approvalForm.value.code = item.code
  approvalForm.value.tradeName = item.name
  approvalForm.value.tradeType = item.assetType
  if (item.price) approvalForm.value.price = Number(item.price)
}

function openTradeDialog(row: any) {
  tradeSearchKeyword.value = ''
  tradeForm.value = {
    portfolioId: row.id, portfolioName: row.name, code: '', name: '',
    type: 2, direction: 1, quantity: 100, price: 10, amount: 1000, settleDays: 1
  }
  showTradeDialog.value = true
}

async function handleFamilyTrade() {
  if (!tradeForm.value.code || !tradeForm.value.name) {
    ElMessage.warning('请填写证券代码和名称')
    return
  }
  await familyTradeApi(family.value.id, {
    portfolioId: tradeForm.value.portfolioId,
    code: tradeForm.value.code,
    name: tradeForm.value.name,
    type: tradeForm.value.type,
    direction: tradeForm.value.direction,
    quantity: tradeForm.value.quantity,
    price: tradeForm.value.price,
    amount: tradeForm.value.amount,
    settleDays: tradeForm.value.type === 1 ? tradeForm.value.settleDays : 1
  })
  showTradeDialog.value = false
  ElMessage.success('交易已提交')
  loadMyFamily()
}

// ========== 添加持仓 ==========

function openAddPositionDialog(row: any) {
  addPositionSearchKeyword.value = ''
  addPositionForm.value = {
    portfolioId: row.id, portfolioName: row.name, code: '', name: '',
    assetType: 2, quantity: 100, price: 10
  }
  showAddPosition.value = true
}

async function handleAddPositionSearch(queryString: string, cb: (results: any[]) => void) {
  if (!queryString || queryString.length < 1) { cb([]); return }
  try {
    const res: any = await searchMarketApi(queryString)
    const suggestions: any[] = []
    const stocks = res.data?.stocks || []
    const funds = res.data?.funds || []
    stocks.forEach((s: any) => suggestions.push({
      value: `${s.stockCode} - ${s.stockName}`,
      code: s.stockCode, name: s.stockName, price: s.currentPrice, assetType: 2
    }))
    funds.forEach((f: any) => suggestions.push({
      value: `${f.fundCode} - ${f.fundName}`,
      code: f.fundCode, name: f.fundName, price: f.nav, assetType: 1
    }))
    cb(suggestions)
  } catch { cb([]) }
}

function handleAddPositionSelect(item: any) {
  addPositionForm.value.code = item.code
  addPositionForm.value.name = item.name
  addPositionForm.value.assetType = item.assetType
  if (item.price) addPositionForm.value.price = Number(item.price)
}

async function handleAddPosition() {
  if (!addPositionForm.value.code || !addPositionForm.value.name) {
    ElMessage.warning('请搜索并选择证券')
    return
  }
  if (addPositionForm.value.quantity <= 0) {
    ElMessage.warning('数量必须大于0')
    return
  }
  await addFamilyPositionApi(family.value.id, {
    portfolioId: addPositionForm.value.portfolioId,
    code: addPositionForm.value.code,
    name: addPositionForm.value.name,
    assetType: addPositionForm.value.assetType,
    quantity: addPositionForm.value.quantity,
    price: addPositionForm.value.price
  })
  showAddPosition.value = false
  ElMessage.success('持仓添加成功')
  loadPortfolios()
}

// ========== 交易记录 ==========

function openOrderHistory(row: any) {
  orderHistoryPortfolioId.value = row.id
  orderHistoryPortfolioName.value = row.name
  orderHistoryPage.value = 1
  orderHistoryData.value = []
  orderHistoryTotal.value = 0
  showOrderHistory.value = true
  loadOrderHistory()
}

async function loadOrderHistory() {
  orderHistoryLoading.value = true
  try {
    const res: any = await getFamilyPortfolioOrdersApi(
      family.value.id, orderHistoryPortfolioId.value,
      orderHistoryPage.value, 20
    )
    orderHistoryData.value = res.data?.records || []
    orderHistoryTotal.value = res.data?.total || 0
  } finally {
    orderHistoryLoading.value = false
  }
}

// ========== 审批（含交易详情） ==========

function openApprovalTradeDialog(row: any) {
  approvalSearchKeyword.value = ''
  approvalForm.value = {
    type: 1, targetPortfolioId: row.id,
    code: '', tradeName: '', tradeType: 2, direction: 1,
    quantity: 100, price: 10, amount: 1000, remark: ''
  }
  showApprovalDialog.value = true
}

async function handleSubmitApproval() {
  if (!approvalForm.value.type) {
    ElMessage.warning('请选择审批类型')
    return
  }
  // detail 格式: code,name,type,direction,quantity,price,amount
  const detail = (approvalForm.value.type === 1 || approvalForm.value.type === 2)
    ? `${approvalForm.value.code},${approvalForm.value.tradeName},${approvalForm.value.tradeType},${approvalForm.value.direction},${approvalForm.value.quantity},${approvalForm.value.price},${approvalForm.value.amount}`
    : approvalForm.value.remark

  await createApprovalApi(family.value.id, {
    type: approvalForm.value.type,
    targetPortfolioId: approvalForm.value.targetPortfolioId,
    detail
  })
  showApprovalDialog.value = false
  approvalForm.value = {
    type: null, targetPortfolioId: null,
    code: '', tradeName: '', tradeType: 2, direction: 1,
    quantity: 100, price: 10, amount: 1000, remark: ''
  }
  ElMessage.success('审批已提交')
  loadApprovals()
}
</script>
