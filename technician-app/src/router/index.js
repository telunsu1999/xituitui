import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '技师登录' }
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '技师工作台', requiresAuth: true }
  },
  {
    path: '/order/:orderId',
    name: 'OrderAction',
    component: () => import('@/views/OrderAction.vue'),
    meta: { title: '订单操作' }
  },
  {
    path: '/wallet',
    name: 'Wallet',
    component: () => import('@/views/Wallet.vue'),
    meta: { title: '我的钱包' }
  },
  {
    path: '/appeal',
    name: 'AppealForm',
    component: () => import('@/views/AppealForm.vue'),
    meta: { title: '申诉中心' }
  },
  {
    path: '/profile',
    name: 'MyProfile',
    component: () => import('@/views/MyProfile.vue'),
    meta: { title: '个人中心' }
  }
]

const router = createRouter({
  // 使用 hash 模式，兼容 H5 部署
  history: createWebHashHistory(),
  routes
})

// 页面标题守卫
router.afterEach((to) => {
  document.title = to.meta.title || '喜推推技师端'
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.name !== 'Login' && !token) {
    next({ name: 'Login' })
  } else {
    next()
  }
})

export default router
