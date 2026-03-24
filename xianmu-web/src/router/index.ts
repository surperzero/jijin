import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { getToken, getUser } from '@/utils/storage'

const Layout = () => import('@/components/common/Layout.vue')

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { guest: true },
  },
  {
    path: '/',
    component: Layout,
    children: [
      { path: '', name: 'Home', component: () => import('@/views/home/HomeView.vue') },
      { path: 'market', name: 'Market', component: () => import('@/views/market/MarketView.vue') },
      { path: 'market/stock/:code', name: 'StockDetail', component: () => import('@/views/market/StockDetail.vue') },
      { path: 'market/fund/:code', name: 'FundDetail', component: () => import('@/views/market/FundDetail.vue') },
      { path: 'portfolio', name: 'Portfolio', component: () => import('@/views/trade/PortfolioList.vue') },
      { path: 'portfolio/:id', name: 'PortfolioDetail', component: () => import('@/views/trade/PortfolioDetail.vue') },
      { path: 'trade/order', name: 'TradeOrder', component: () => import('@/views/trade/TradeOrder.vue') },
      { path: 'trade/stock', name: 'StockTrade', component: () => import('@/views/trade/StockTrade.vue') },
      { path: 'trade/fund', name: 'FundTrade', component: () => import('@/views/trade/FundTrade.vue') },
      { path: 'trade/history', name: 'OrderHistory', component: () => import('@/views/trade/OrderHistory.vue') },
      { path: 'watchlist', name: 'Watchlist', component: () => import('@/views/trade/Watchlist.vue') },
      { path: 'social', name: 'Social', component: () => import('@/views/social/FeedView.vue') },
      { path: 'social/post/:id', name: 'PostDetail', component: () => import('@/views/social/PostDetail.vue') },
      { path: 'social/rank', name: 'Leaderboard', component: () => import('@/views/social/Leaderboard.vue') },
      { path: 'ai', name: 'AiDiagnose', component: () => import('@/views/ai/AiDiagnose.vue') },
      { path: 'ai/chat', name: 'AiChat', component: () => import('@/views/ai/AiChat.vue') },
      { path: 'goal', name: 'Goal', component: () => import('@/views/goal/GoalList.vue') },
      { path: 'goal/create', name: 'GoalCreate', component: () => import('@/views/goal/GoalCreate.vue') },
      { path: 'goal/:id', name: 'GoalDetail', component: () => import('@/views/goal/GoalDetail.vue') },
      { path: 'family', name: 'Family', component: () => import('@/views/family/FamilyHome.vue') },
      { path: 'trade/footprint', name: 'Footprint', component: () => import('@/views/trade/FootprintList.vue') },
      { path: 'discover', name: 'Discover', component: () => import('@/views/discover/DiscoverView.vue') },
      { path: 'news', name: 'News', component: () => import('@/views/news/NewsList.vue') },
      { path: 'settings', name: 'Settings', component: () => import('@/views/settings/SettingsView.vue') },
      // Admin
      { path: 'admin/users', name: 'AdminUsers', component: () => import('@/views/admin/AdminUsers.vue'), meta: { admin: true } },
      { path: 'admin/ai', name: 'AdminAi', component: () => import('@/views/admin/AdminAi.vue'), meta: { admin: true } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = getToken()
  if (to.meta.guest) {
    if (token) {
      next('/')
    } else {
      next()
    }
  } else if (!token) {
    next('/login')
  } else if (to.meta.admin) {
    const user = getUser()
    if (user?.role === 1) {
      next()
    } else {
      next('/')
    }
  } else {
    next()
  }
})

export default router
