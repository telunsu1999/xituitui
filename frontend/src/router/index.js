import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录 - 喜推推' }
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '喜推推', requiresAuth: true }
  },
  {
    path: '/service/:id',
    name: 'ServiceDetail',
    component: () => import('@/views/ServiceDetail.vue'),
    meta: { title: '服务详情' }
  },
  {
    path: '/order/confirm',
    name: 'OrderConfirm',
    component: () => import('@/views/OrderConfirm.vue'),
    meta: { title: '确认订单' }
  },
  {
    path: '/order/tracking/:orderId',
    name: 'OrderTracking',
    component: () => import('@/views/OrderTracking.vue'),
    meta: { title: '订单追踪' }
  },
  {
    path: '/orders',
    name: 'MyOrders',
    component: () => import('@/views/MyOrders.vue'),
    meta: { title: '我的订单' }
  },
  {
    path: '/technician/:id',
    name: 'TechnicianDetail',
    component: () => import('@/views/TechnicianDetail.vue'),
    meta: { title: '技师详情' }
  },
  {
    path: '/service-list',
    name: 'ServiceCategoryList',
    component: () => import('@/views/ServiceCategoryList.vue'),
    meta: { title: '服务列表' }
  },
  {
    path: '/technician-page/:technicianId',
    name: 'TechnicianServiceList',
    component: () => import('@/views/TechnicianServiceList.vue'),
    meta: { title: '技师主页' }
  },
  {
    path: '/categories-all',
    name: 'AllCategories',
    component: () => import('@/views/AllCategories.vue'),
    meta: { title: '全部分类' }
  },
  {
    path: '/technicians-all',
    name: 'AllTechnicians',
    component: () => import('@/views/AllTechnicians.vue'),
    meta: { title: '全部技师' }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile.vue'),
    meta: { title: '个人中心' }
  },
  {
    path: '/change-password',
    name: 'ChangePassword',
    component: () => import('@/views/ChangePassword.vue'),
    meta: { title: '修改密码' }
  }
]

const router = createRouter({
  // 使用 hash 模式，兼容 H5 部署（无需服务端 fallback）
  history: createWebHashHistory(),
  routes
})

// 页面标题守卫
router.afterEach((to) => {
  document.title = to.meta.title || '喜推推'
})

// 路由守卫：未登录跳转到登录页
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.name !== 'Login' && !token) {
    next({ name: 'Login' })
  } else {
    next()
  }
})

export default router
