import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '门店登录' }
  },
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { title: '数据大盘 - 喜推推门店管理', requiresAuth: true }
  },
  {
    path: '/orders',
    name: 'OrderList',
    component: () => import('@/views/OrderList.vue'),
    meta: { title: '订单管理 - 喜推推门店管理' }
  },
  {
    path: '/technicians',
    name: 'TechnicianManage',
    component: () => import('@/views/TechnicianManage.vue'),
    meta: { title: '技师管理 - 喜推推门店管理' }
  },
  {
    path: '/settlement',
    name: 'Settlement',
    component: () => import('@/views/Settlement.vue'),
    meta: { title: '资金结算 - 喜推推门店管理' }
  },
  {
    path: '/appeals',
    name: 'AppealList',
    component: () => import('@/views/AppealList.vue'),
    meta: { title: '申诉中心 - 喜推推门店管理' }
  },
  {
    path: '/technician/profile/:id',
    name: 'TechnicianProfile',
    component: () => import('@/views/TechnicianProfile.vue'),
    meta: { title: '技师档案 - 喜推推门店管理' }
  },
  {
    path: '/technician/invite',
    name: 'TechnicianInvite',
    component: () => import('@/views/TechnicianInvite.vue'),
    meta: { title: '添加技师 - 喜推推门店管理' }
  },
  {
    path: '/change-password',
    name: 'ChangePassword',
    component: () => import('@/views/ChangePassword.vue'),
    meta: { title: '修改密码 - 喜推推门店管理' }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.afterEach((to) => {
  document.title = to.meta.title || '喜推推门店管理后台'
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
