<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import AppSidebar from '@/components/shell/AppSidebar.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const sidebarOpen = ref(false)

const title = computed(() => String(route.meta.title || 'Xianmu'))

async function logout() {
  await userStore.logout()
  await router.push('/login')
}

onMounted(() => {
  userStore.syncFromStorage()
})

watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  },
)
</script>

<template>
  <div class="shell-root">
    <div
      v-if="sidebarOpen"
      class="shell-backdrop"
      @click="sidebarOpen = false"
    />
    <AppSidebar
      :open="sidebarOpen"
      @close="sidebarOpen = false"
    />

    <div class="shell-main">
      <AppHeader
        :title="title"
        :user="userStore.userInfo"
        @toggle-sidebar="sidebarOpen = !sidebarOpen"
        @logout="logout"
      />

      <main class="shell-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell-root {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
}

.shell-main {
  min-width: 0;
  display: grid;
  grid-template-rows: auto 1fr;
}

.shell-content {
  padding: 28px 28px 36px;
}

.shell-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 32, 0.48);
  z-index: 19;
}

@media (max-width: 1080px) {
  .shell-root {
    grid-template-columns: 1fr;
  }

  .shell-content {
    padding: 22px 18px 28px;
  }
}
</style>
