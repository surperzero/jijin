<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import PanelSection from '@/components/data/PanelSection.vue'
import { getPortfolioDetailApi, getPortfolioListApi, getPortfolioOrdersApi, getPositionsApi, refreshPortfolioApi } from '@/api/trade'
import { formatCurrency, formatPercent } from '@/utils/format'

const loading = ref(false)
const portfolios = ref<any[]>([])
const selectedId = ref<number | null>(null)
const detail = ref<any | null>(null)
const positions = ref<any[]>([])
const orders = ref<any[]>([])

const selectedPortfolio = computed(() => portfolios.value.find((item) => item.id === selectedId.value) || null)

async function loadPortfolios() {
  try {
    const response = await getPortfolioListApi()
    portfolios.value = response.data || []
    if (!selectedId.value && portfolios.value.length) {
      selectedId.value = portfolios.value[0].id
    }
  } catch {
    portfolios.value = []
    selectedId.value = null
  }
}

async function loadDetail(id: number) {
  loading.value = true
  try {
    const [detailRes, positionRes, orderRes] = await Promise.all([
      getPortfolioDetailApi(id),
      getPositionsApi(id),
      getPortfolioOrdersApi(id, 1, 8),
    ])

    detail.value = detailRes.data
    positions.value = positionRes.data || []
    orders.value = orderRes.data?.records || []
  } catch {
    detail.value = null
    positions.value = []
    orders.value = []
  } finally {
    loading.value = false
  }
}

async function refreshSelected() {
  if (!selectedId.value) {
    return
  }
  try {
    await refreshPortfolioApi(selectedId.value)
    await loadDetail(selectedId.value)
  } catch {
    // Errors are surfaced by the shared request layer.
  }
}

watch(selectedId, (value) => {
  if (value) {
    void loadDetail(value)
  }
})

onMounted(async () => {
  await loadPortfolios()
})
</script>

<template>
  <div class="page">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">
          组合台账
        </p>
        <h1 class="page-title">
          账本、持仓与交易痕迹，一页读完。
        </h1>
        <p class="page-subtitle">
          用更稳定的结构展示组合、持仓和订单，而不是把所有数据生硬堆成表格。
        </p>
      </div>
      <div class="button-row">
        <button
          class="btn secondary"
          @click="refreshSelected"
        >
          刷新当前组合
        </button>
      </div>
    </header>

    <section class="portfolio-grid">
      <PanelSection
        title="组合列表"
        eyebrow="组合地图"
        subtitle="选择一个组合后，持仓和订单都留在同一上下文里，不再跳转散开。"
      >
        <div
          v-if="portfolios.length"
          class="list-stack"
        >
          <button
            v-for="item in portfolios"
            :key="item.id"
            class="portfolio-card"
            :class="{ active: selectedId === item.id }"
            @click="selectedId = item.id"
          >
            <div>
              <strong>{{ item.name }}</strong>
              <p class="muted">
                {{ item.description || '暂无组合说明' }}
              </p>
            </div>
            <div class="portfolio-meta">
              <span>{{ formatCurrency(item.totalAmount) }}</span>
              <span :class="Number(item.totalProfit) >= 0 ? 'positive' : 'negative'">{{ formatPercent(item.profitRate) }}</span>
            </div>
          </button>
        </div>
        <div
          v-else
          class="empty-state"
        >
          还没有投资组合数据。
        </div>
      </PanelSection>

      <div class="panel-grid">
        <PanelSection
          title="当前组合"
          eyebrow="上下文"
          subtitle="用更像业务面板的方式呈现当前选中组合，而不是冷冰冰的一块详情区。"
        >
          <div
            v-if="selectedPortfolio"
            class="hero-summary"
          >
            <div>
              <h3>{{ selectedPortfolio.name }}</h3>
              <p class="muted">
                {{ selectedPortfolio.description || '这个组合还没有补充描述。' }}
              </p>
            </div>
            <div class="summary-values">
              <strong>{{ formatCurrency(detail?.totalAmount || selectedPortfolio.totalAmount) }}</strong>
              <span :class="Number(detail?.profitRate || selectedPortfolio.profitRate) >= 0 ? 'positive' : 'negative'">
                {{ formatPercent(detail?.profitRate || selectedPortfolio.profitRate) }}
              </span>
            </div>
          </div>
          <div
            v-else
            class="empty-state"
          >
            请选择一个组合查看详情。
          </div>
        </PanelSection>

        <PanelSection
          title="持仓分布"
          eyebrow="持仓明细"
          subtitle="数量、市值和盈亏在一眼内读清，方便快速判断组合结构。"
        >
          <table
            v-if="positions.length"
            class="data-table"
          >
            <thead>
              <tr>
                <th>资产</th>
                <th>数量</th>
                <th>市值</th>
                <th>盈亏</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="position in positions"
                :key="position.id || position.code"
              >
                <td>
                  <strong>{{ position.name }}</strong>
                  <div class="muted">
                    {{ position.code }}
                  </div>
                </td>
                <td>{{ position.quantity }}</td>
                <td>{{ formatCurrency(position.marketValue) }}</td>
                <td :class="Number(position.profit) >= 0 ? 'positive' : 'negative'">
                  {{ formatCurrency(position.profit) }}
                </td>
              </tr>
            </tbody>
          </table>
          <div
            v-else
            class="empty-state"
          >
            {{ loading ? '正在加载持仓...' : '该组合当前还没有持仓。' }}
          </div>
        </PanelSection>

        <PanelSection
          title="最近订单"
          eyebrow="交易痕迹"
          subtitle="保留最近的下单轨迹，方便把动作与结果放在一起看。"
        >
          <table
            v-if="orders.length"
            class="data-table"
          >
            <thead>
              <tr>
                <th>订单</th>
                <th>方向</th>
                <th>金额</th>
                <th>状态</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="order in orders"
                :key="order.id || order.orderNo"
              >
                <td>
                  <strong>{{ order.name }}</strong>
                  <div class="muted">
                    {{ order.orderNo }}
                  </div>
                </td>
                <td>{{ order.direction === 1 ? '买入' : '卖出' }}</td>
                <td>{{ formatCurrency(order.amount) }}</td>
                <td><span class="chip">{{ order.status }}</span></td>
              </tr>
            </tbody>
          </table>
          <div
            v-else
            class="empty-state"
          >
            {{ loading ? '正在加载订单...' : '当前还没有订单记录。' }}
          </div>
        </PanelSection>
      </div>
    </section>
  </div>
</template>

<style scoped>
.portfolio-grid {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: 20px;
}

.portfolio-card {
  width: 100%;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.54);
  text-align: left;
}

.portfolio-card.active {
  border-color: rgba(195, 79, 28, 0.34);
  box-shadow: inset 0 0 0 1px rgba(195, 79, 28, 0.18);
}

.portfolio-meta {
  display: grid;
  gap: 6px;
  text-align: right;
}

.hero-summary {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-end;
}

.summary-values {
  display: grid;
  gap: 6px;
  text-align: right;
}

.summary-values strong {
  font-family: var(--font-display);
  font-size: 2rem;
}

@media (max-width: 1080px) {
  .portfolio-grid {
    grid-template-columns: 1fr;
  }

  .hero-summary {
    flex-direction: column;
    align-items: flex-start;
  }

  .summary-values {
    text-align: left;
  }
}
</style>
