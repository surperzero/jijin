<script setup lang="ts">
import type { MetricItem } from '@/types/domain'

defineProps<{
  item: MetricItem
}>()
</script>

<template>
  <article class="metric surface">
    <p class="metric-label">
      {{ item.label }}
    </p>
    <strong class="metric-value">{{ item.value }}</strong>
    <div class="metric-footer">
      <span
        class="chip"
        :class="item.tone"
      >{{ item.tone === 'good' ? '健康' : item.tone === 'alert' ? '关注' : '基线' }}</span>
      <span class="muted">{{ item.hint || '来自已接入服务的实时数据' }}</span>
    </div>
  </article>
</template>

<style scoped>
.metric {
  padding: 20px;
  display: grid;
  gap: 16px;
}

.metric-label {
  color: var(--muted);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  font-size: 12px;
  font-weight: 700;
}

.metric-value {
  font-family: var(--font-display);
  font-size: clamp(1.7rem, 3vw, 2.4rem);
}

.metric-footer {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  font-size: 13px;
}
</style>
