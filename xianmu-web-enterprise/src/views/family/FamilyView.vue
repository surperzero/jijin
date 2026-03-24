<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { contributeApi, createFamilyApi, getApprovalListApi, getContributionsApi, getFamilyPortfoliosApi, getMembersApi, getMyFamilyApi, joinFamilyApi } from '@/api/family'
import { formatCurrency, formatDate } from '@/utils/format'

const family = ref<any | null>(null)
const members = ref<any[]>([])
const portfolios = ref<any[]>([])
const approvals = ref<any[]>([])
const contributions = ref<any[]>([])
const createName = ref('')
const inviteCode = ref('')
const contributionAmount = ref('')

async function loadFamilyWorkspace() {
  try {
    const familyRes = await getMyFamilyApi()
    family.value = familyRes.data

    if (!family.value?.id) {
      members.value = []
      portfolios.value = []
      approvals.value = []
      contributions.value = []
      return
    }

    const familyId = family.value.id
    const [memberRes, portfolioRes, approvalRes, contributionRes] = await Promise.allSettled([
      getMembersApi(familyId),
      getFamilyPortfoliosApi(familyId),
      getApprovalListApi(familyId),
      getContributionsApi(familyId),
    ])

    members.value = memberRes.status === 'fulfilled' ? memberRes.value.data || [] : []
    portfolios.value = portfolioRes.status === 'fulfilled' ? portfolioRes.value.data || [] : []
    approvals.value = approvalRes.status === 'fulfilled' ? approvalRes.value.data || [] : []
    contributions.value = contributionRes.status === 'fulfilled' ? contributionRes.value.data || [] : []
  } catch {
    family.value = null
    members.value = []
    portfolios.value = []
    approvals.value = []
    contributions.value = []
  }
}

async function createFamily() {
  if (!createName.value.trim()) {
    ElMessage.warning('请输入家庭名称')
    return
  }

  await createFamilyApi({ name: createName.value.trim() })
  ElMessage.success('家庭空间已创建')
  createName.value = ''
  await loadFamilyWorkspace()
}

async function joinFamily() {
  if (!inviteCode.value.trim()) {
    ElMessage.warning('请输入邀请码')
    return
  }

  await joinFamilyApi(inviteCode.value.trim())
  ElMessage.success('申请已提交')
  inviteCode.value = ''
}

async function contribute() {
  if (!family.value?.id) {
    return
  }

  const amount = Number(contributionAmount.value)
  if (!amount || amount <= 0) {
    ElMessage.warning('请输入有效的出资金额')
    return
  }

  await contributeApi(family.value.id, amount)
  ElMessage.success('出资记录已保存')
  contributionAmount.value = ''
  await loadFamilyWorkspace()
}

onMounted(loadFamilyWorkspace)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          家庭协同
        </p>
        <h1 class="page-title">
          让家庭资金决策进入同一套操作语言。
        </h1>
        <p class="page-subtitle">
          家庭空间不再像表单页面，而是围绕审批、出资和共享组合建立协同界面。
        </p>
      </div>
    </header>

    <section
      v-if="!family?.id"
      class="family-entry-grid"
    >
      <PanelSection
        title="创建家庭空间"
        eyebrow="初始化"
        subtitle="不用跳页，直接建立新的家庭资金协作空间。"
      >
        <div class="field">
          <label>家庭名称</label>
          <input
            v-model="createName"
            placeholder="例如周家财富室"
          >
        </div>
        <div class="button-row">
          <button
            class="btn primary"
            @click="createFamily"
          >
            创建家庭
          </button>
        </div>
      </PanelSection>

      <PanelSection
        title="通过邀请码加入"
        eyebrow="加入入口"
        subtitle="如果家庭空间已存在，可以在同一界面直接申请加入。"
      >
        <div class="field">
          <label>邀请码</label>
          <input
            v-model="inviteCode"
            placeholder="请输入邀请码"
          >
        </div>
        <div class="button-row">
          <button
            class="btn secondary"
            @click="joinFamily"
          >
            提交申请
          </button>
        </div>
      </PanelSection>
    </section>

    <template v-else>
      <section class="stat-grid">
        <article class="surface family-stat">
          <p class="page-eyebrow">
            家庭空间
          </p>
          <strong>{{ family.name }}</strong>
          <span class="muted">{{ family.inviteCode }}</span>
        </article>
        <article class="surface family-stat">
          <p class="page-eyebrow">
            成员数量
          </p>
          <strong>{{ family.memberCount }}</strong>
          <span class="muted">共同协作成员</span>
        </article>
        <article class="surface family-stat">
          <p class="page-eyebrow">
            家庭余额
          </p>
          <strong>{{ formatCurrency(family.balance) }}</strong>
          <span class="muted">当前可用家庭资金</span>
        </article>
      </section>

      <section class="family-grid">
        <PanelSection
          title="成员清单"
          eyebrow="协作圈层"
          subtitle="共享权限必须清晰可见，不能藏在难找的二级页签里。"
        >
          <table
            v-if="members.length"
            class="data-table"
          >
            <thead><tr><th>成员</th><th>角色</th><th>加入时间</th></tr></thead>
            <tbody>
              <tr
                v-for="member in members"
                :key="member.id"
              >
                <td>{{ member.nickname || member.userId }}</td>
                <td>{{ member.role === 1 ? '管理员' : '成员' }}</td>
                <td>{{ formatDate(member.joinedAt) }}</td>
              </tr>
            </tbody>
          </table>
          <div
            v-else
            class="empty-state"
          >
            暂无成员数据。
          </div>
        </PanelSection>

        <PanelSection
          title="出资记录"
          eyebrow="资金流转"
          subtitle="把历史出资和下一步操作放在一起，方便连续处理。"
        >
          <div class="button-row">
            <div class="search-inline">
              <input
                v-model="contributionAmount"
                type="number"
                placeholder="输入出资金额"
              >
            </div>
            <button
              class="btn primary"
              @click="contribute"
            >
              新增出资
            </button>
          </div>
          <table
            v-if="contributions.length"
            class="data-table"
          >
            <thead><tr><th>成员</th><th>金额</th><th>类型</th></tr></thead>
            <tbody>
              <tr
                v-for="item in contributions.slice(0, 6)"
                :key="item.id"
              >
                <td>{{ item.userId }}</td>
                <td>{{ formatCurrency(item.amount) }}</td>
                <td>{{ item.type === 1 ? '流入' : '流出' }}</td>
              </tr>
            </tbody>
          </table>
        </PanelSection>

        <PanelSection
          title="共享组合"
          eyebrow="组合协同"
          subtitle="家庭组合应该和负责它的人放在同一个协作视图里。"
        >
          <div
            v-if="portfolios.length"
            class="list-stack"
          >
            <article
              v-for="portfolio in portfolios"
              :key="portfolio.id"
              class="story-row"
            >
              <strong>{{ portfolio.name }}</strong>
              <span class="muted">{{ formatCurrency(portfolio.totalAmount) }}</span>
            </article>
          </div>
          <div
            v-else
            class="empty-state"
          >
            暂无家庭组合。
          </div>
        </PanelSection>

        <PanelSection
          title="审批队列"
          eyebrow="治理流程"
          subtitle="待处理事项必须显性展示，避免埋没在角落里。"
        >
          <div
            v-if="approvals.length"
            class="list-stack"
          >
            <article
              v-for="approval in approvals.slice(0, 6)"
              :key="approval.id"
              class="story-row"
            >
              <strong>审批类型 {{ approval.type }}</strong>
              <span class="muted">当前状态 {{ approval.status }}</span>
            </article>
          </div>
          <div
            v-else
            class="empty-state"
          >
            当前没有待审批事项。
          </div>
        </PanelSection>
      </section>
    </template>
  </div>
</template>

<style scoped>
.family-entry-grid,
.family-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.family-stat {
  padding: 20px;
  display: grid;
  gap: 10px;
}

.family-stat strong {
  font-family: var(--font-display);
  font-size: 2rem;
}

.search-inline {
  min-width: 160px;
}

.search-inline input {
  width: 100%;
  border-radius: 999px;
  border: 1px solid var(--line);
  padding: 14px 16px;
  background: rgba(255, 255, 255, 0.88);
}

@media (max-width: 960px) {
  .family-entry-grid,
  .family-grid {
    grid-template-columns: 1fr;
  }
}
</style>
