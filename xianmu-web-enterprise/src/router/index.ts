import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { getToken, getUser } from '@/utils/storage'

const AppShell = () => import('@/layouts/AppShell.vue')

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { guest: true, title: '登录指挥台' },
  },
  {
    path: '/',
    component: AppShell,
    children: [
      { path: '', redirect: '/overview' },
      { path: 'overview', name: 'Overview', component: () => import('@/views/overview/OverviewView.vue'), meta: { title: '总览看板' } },
      { path: 'market', name: 'Market', component: () => import('@/views/market/MarketView.vue'), meta: { title: '市场雷达' } },
      { path: 'portfolio', name: 'Portfolio', component: () => import('@/views/portfolio/PortfolioView.vue'), meta: { title: '组合台账' } },
      { path: 'goals', name: 'Goals', component: () => import('@/views/goals/GoalsView.vue'), meta: { title: '目标系统' } },
      { path: 'family', name: 'Family', component: () => import('@/views/family/FamilyView.vue'), meta: { title: '家庭协同' } },
      { path: 'ai', name: 'AI', component: () => import('@/views/ai/AiWorkspaceView.vue'), meta: { title: 'AI 投研台' } },
      { path: 'social', name: 'Social', component: () => import('@/views/social/SocialView.vue'), meta: { title: '社区脉搏' } },
      { path: 'news', name: 'News', component: () => import('@/views/news/NewsView.vue'), meta: { title: '资讯信号' } },
      { path: 'settings', name: 'Settings', component: () => import('@/views/settings/SettingsView.vue'), meta: { title: '系统设置' } },
      { path: 'admin', name: 'Admin', component: () => import('@/views/admin/AdminView.vue'), meta: { title: '管理控制台', admin: true } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  document.title = `${String(to.meta.title || '仙木')} | 仙木财富系统`
  const token = getToken()

  if (to.meta.guest) {
    if (token) {
      next('/overview')
    } else {
      next()
    }
    return
  }

  if (!token) {
    next('/login')
    return
  }

  if (to.meta.admin) {
    const user = getUser()
    if (user?.role === 1) {
      next()
    } else {
      next('/overview')
    }
    return
  }

  next()
})

export default router
