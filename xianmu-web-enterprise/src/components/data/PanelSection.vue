<script setup lang="ts">
defineProps<{
  title: string
  eyebrow?: string
  subtitle?: string
}>()
</script>

<template>
  <section class="panel surface">
    <header class="panel-head">
      <div>
        <p
          v-if="eyebrow"
          class="page-eyebrow"
        >
          {{ eyebrow }}
        </p>
        <h3>{{ title }}</h3>
      </div>
      <p
        v-if="subtitle"
        class="muted panel-subtitle"
      >
        {{ subtitle }}
      </p>
    </header>
    <div class="panel-body">
      <slot />
    </div>
  </section>
</template>

<style scoped>
.panel {
  padding: 20px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 18px;
}

.panel-head h3 {
  font-size: 1.2rem;
}

.panel-subtitle {
  max-width: 320px;
  text-align: right;
  line-height: 1.6;
}

.panel-body {
  display: grid;
  gap: 16px;
}

@media (max-width: 760px) {
  .panel-head {
    flex-direction: column;
  }

  .panel-subtitle {
    text-align: left;
  }
}
</style>
