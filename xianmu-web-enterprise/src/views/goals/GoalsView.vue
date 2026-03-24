<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelSection from '@/components/data/PanelSection.vue'
import { createGoalApi, getGoalListApi, getGoalProgressApi } from '@/api/goal'
import { formatCurrency, formatDate, formatPercent } from '@/utils/format'

const goals = ref<any[]>([])
const selectedId = ref<number | null>(null)
const progress = ref<any | null>(null)
const form = ref({ name: '', targetAmount: '', deadline: '', scene: '1', riskLevel: '1' })

const selectedGoal = computed(() => goals.value.find((goal) => goal.id === selectedId.value) || null)

async function loadGoals() {
  try {
    const response = await getGoalListApi()
    goals.value = response.data || []
    if (!selectedId.value && goals.value.length) {
      selectedId.value = goals.value[0].id
      await loadProgress(goals.value[0].id)
    }
  } catch {
    goals.value = []
  }
}

async function loadProgress(goalId: number) {
  try {
    const response = await getGoalProgressApi(goalId)
    progress.value = response.data
  } catch {
    progress.value = null
  }
}

async function createGoal() {
  if (!form.value.name.trim()) {
    ElMessage.warning('请输入目标名称')
    return
  }

  if (!Number(form.value.targetAmount) || Number(form.value.targetAmount) <= 0) {
    ElMessage.warning('请输入有效的目标金额')
    return
  }

  if (!form.value.deadline) {
    ElMessage.warning('请选择截止日期')
    return
  }

  await createGoalApi({
    name: form.value.name.trim(),
    targetAmount: Number(form.value.targetAmount),
    deadline: form.value.deadline,
    scene: Number(form.value.scene),
    riskLevel: Number(form.value.riskLevel),
  })
  ElMessage.success('目标已创建')
  form.value = { name: '', targetAmount: '', deadline: '', scene: '1', riskLevel: '1' }
  await loadGoals()
}

onMounted(loadGoals)
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          目标系统
        </p>
        <h1 class="page-title">
          把抽象愿望，变成可执行的资金计划。
        </h1>
        <p class="page-subtitle">
          目标只有和进度、期限压力并排出现时才真正有用，而不是藏在另一个弹窗或子页面里。
        </p>
      </div>
    </header>

    <section class="goals-grid">
      <PanelSection
        title="新建目标"
        eyebrow="目标配置"
        subtitle="快速录入关键字段，让策略规划立即开始。"
      >
        <div class="form-grid">
          <div class="field">
            <label>目标名称</label>
            <input
              v-model="form.name"
              placeholder="例如退休储备、教育金、购房金"
            >
          </div>
          <div class="field">
            <label>目标金额</label>
            <input
              v-model="form.targetAmount"
              type="number"
              placeholder="例如 500000"
            >
          </div>
          <div class="field">
            <label>截止日期</label>
            <input
              v-model="form.deadline"
              type="date"
            >
          </div>
          <div class="field">
            <label>目标场景</label>
            <select v-model="form.scene">
              <option value="1">
                增值型
              </option>
              <option value="2">
                稳健型
              </option>
              <option value="3">
                人生事件
              </option>
            </select>
          </div>
          <div class="field">
            <label>风险等级</label>
            <select v-model="form.riskLevel">
              <option value="1">
                保守
              </option>
              <option value="2">
                平衡
              </option>
              <option value="3">
                进取
              </option>
            </select>
          </div>
        </div>
        <div class="button-row">
          <button
            class="btn primary"
            @click="createGoal"
          >
            创建目标
          </button>
        </div>
      </PanelSection>

      <PanelSection
        title="目标列表"
        eyebrow="进行中目标"
        subtitle="选择一个目标后，直接查看当前进度状态。"
      >
        <div
          v-if="goals.length"
          class="goal-list"
        >
          <button
            v-for="goal in goals"
            :key="goal.id"
            class="goal-entry"
            :class="{ active: selectedId === goal.id }"
            @click="selectedId = goal.id; loadProgress(goal.id)"
          >
            <div>
              <strong>{{ goal.name }}</strong>
              <p class="muted">
                截止于 {{ formatDate(goal.deadline) }}
              </p>
            </div>
            <span>{{ formatCurrency(goal.targetAmount) }}</span>
          </button>
        </div>
        <div
          v-else
          class="empty-state"
        >
          暂无目标数据。
        </div>
      </PanelSection>
    </section>

    <PanelSection
      title="目标进度"
      eyebrow="进度视图"
      subtitle="用更易读的卡片表达进展，而不是裸露的数据回显。"
    >
      <div
        v-if="selectedGoal && progress"
        class="progress-grid"
      >
        <article class="surface progress-card">
          <p class="page-eyebrow">
            当前金额
          </p>
          <strong>{{ formatCurrency(progress.currentAmount) }}</strong>
          <span class="muted">{{ selectedGoal.name }}</span>
        </article>
        <article class="surface progress-card">
          <p class="page-eyebrow">
            目标金额
          </p>
          <strong>{{ formatCurrency(progress.targetAmount) }}</strong>
          <span class="muted">风险等级 {{ selectedGoal.riskLevel ?? '--' }}</span>
        </article>
        <article class="surface progress-card">
          <p class="page-eyebrow">
            完成度
          </p>
          <strong>{{ formatPercent(progress.progressRate) }}</strong>
          <span class="muted">场景 {{ selectedGoal.scene ?? '--' }}</span>
        </article>
      </div>
      <div
        v-else
        class="empty-state"
      >
        请选择一个目标查看进度曲线。
      </div>
    </PanelSection>
  </div>
</template>

<style scoped>
.goals-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: 1.1fr 0.9fr;
}

.goal-list {
  display: grid;
  gap: 12px;
}

.goal-entry {
  width: 100%;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  padding: 18px;
  border-radius: 18px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.54);
  text-align: left;
}

.goal-entry.active {
  border-color: rgba(15, 118, 110, 0.3);
}

.progress-grid {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.progress-card {
  padding: 20px;
  display: grid;
  gap: 10px;
}

.progress-card strong {
  font-size: 2rem;
  font-family: var(--font-display);
}

@media (max-width: 960px) {
  .goals-grid,
  .progress-grid {
    grid-template-columns: 1fr;
  }
}
</style>
