import { createRouter, createWebHistory } from 'vue-router'
import { hasPermission, isVisibleForEnterprise } from '@/config/permissions'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'Odometer' }
      },
      // Resource Management
      {
        path: 'resource/company',
        name: 'ResourceCompany',
        component: () => import('@/views/resource/company.vue'),
        meta: { title: '企业信息', icon: 'OfficeBuilding', group: 'resource' }
      },
      {
        path: 'resource/vehicle',
        name: 'ResourceVehicle',
        component: () => import('@/views/resource/vehicle.vue'),
        meta: { title: '车辆管理', icon: 'Van', group: 'resource' }
      },
      {
        path: 'resource/tank',
        name: 'ResourceTank',
        component: () => import('@/views/resource/tank.vue'),
        meta: { title: '储罐管理', icon: 'Coin', group: 'resource' }
      },
      {
        path: 'resource/facility',
        name: 'ResourceFacility',
        component: () => import('@/views/resource/facility.vue'),
        meta: { title: '储氢设施', icon: 'Grid', group: 'resource' }
      },
      {
        path: 'resource/personnel',
        name: 'ResourcePersonnel',
        component: () => import('@/views/resource/personnel.vue'),
        meta: { title: '人员管理', icon: 'UserFilled', group: 'resource' }
      },
      {
        path: 'resource/inspection',
        name: 'ResourceInspection',
        component: () => import('@/views/resource/inspection.vue'),
        meta: { title: '检验提醒', icon: 'BellFilled', group: 'resource' }
      },
      // Market
      {
        path: 'market/publish',
        name: 'MarketPublish',
        component: () => import('@/views/market/publish.vue'),
        meta: { title: '发布需求', icon: 'Plus', group: 'market' }
      },
      {
        path: 'market/hall',
        name: 'MarketHall',
        component: () => import('@/views/market/hall.vue'),
        meta: { title: '市场大厅', icon: 'Shop', group: 'market' }
      },
      {
        path: 'market/demand/:id',
        name: 'DemandDetail',
        component: () => import('@/views/market/demand-detail.vue'),
        meta: { title: '需求详情', group: 'market' },
        props: true
      },
      {
        path: 'market/my-demands',
        name: 'MarketMyDemands',
        component: () => import('@/views/market/my-demands.vue'),
        meta: { title: '我的需求', icon: 'Document', group: 'market' }
      },
      {
        path: 'market/my-bids',
        name: 'MarketMyBids',
        component: () => import('@/views/market/my-bids.vue'),
        meta: { title: '我的报价', icon: 'Money', group: 'market' }
      },
      {
        path: 'market/drafts',
        name: 'MarketDrafts',
        component: () => import('@/views/market/drafts.vue'),
        meta: { title: '我的草稿', icon: 'EditPen', group: 'market' }
      },
      // Orders
      {
        path: 'order/list',
        name: 'OrderList',
        component: () => import('@/views/order/list.vue'),
        meta: { title: '订单列表', icon: 'List', group: 'order' }
      },
      {
        path: 'order/my-tasks',
        name: 'OrderMyTasks',
        component: () => import('@/views/order/my-tasks.vue'),
        meta: { title: '我的任务', icon: 'Notebook', group: 'order' }
      },
      {
        path: 'order/warehouse',
        name: 'OrderWarehouse',
        component: () => import('@/views/order/warehouse.vue'),
        meta: { title: '仓管待办', icon: 'Box', group: 'order' }
      },
      {
        path: 'order/detail/:id',
        name: 'OrderDetail',
        component: () => import('@/views/order/detail.vue'),
        meta: { title: '订单详情', public: false },
        props: true
      },
      {
        path: 'order/route-plan',
        name: 'RoutePlan',
        component: () => import('@/views/order/route-plan.vue'),
        meta: { title: '路径规划', group: 'order' }
      },
      // Monitor
      {
        path: 'monitor/vehicle',
        name: 'MonitorVehicle',
        component: () => import('@/views/monitor/vehicle.vue'),
        meta: { title: '车辆监控', icon: 'Monitor', group: 'monitor' }
      },
      {
        path: 'monitor/facility',
        name: 'MonitorFacility',
        component: () => import('@/views/monitor/facility.vue'),
        meta: { title: '设施监控', icon: 'Cpu', group: 'monitor' }
      },
      {
        path: 'monitor/bog',
        name: 'MonitorBog',
        component: () => import('@/views/monitor/bog.vue'),
        meta: { title: 'BOG风险', icon: 'WarningFilled', group: 'monitor' }
      },
      {
        path: 'monitor/alarm',
        name: 'MonitorAlarm',
        component: () => import('@/views/monitor/alarm.vue'),
        meta: { title: '告警管理', icon: 'Bell', group: 'monitor' }
      },
      {
        path: 'monitor/alarm-rule',
        name: 'MonitorAlarmRule',
        component: () => import('@/views/monitor/alarm-rule.vue'),
        meta: { title: '告警规则', icon: 'SetUp', group: 'monitor' }
      },
      {
        path: 'monitor/exception',
        name: 'MonitorException',
        component: () => import('@/views/monitor/exception.vue'),
        meta: { title: '异常报告', icon: 'Warning', group: 'monitor' }
      },
      {
        path: 'monitor/certificate-warning',
        name: 'MonitorCertWarning',
        component: () => import('@/views/monitor/certificate-warning.vue'),
        meta: { title: '证书到期预警', icon: 'BellFilled', group: 'monitor' }
      },
      // Reports
      {
        path: 'report/overview',
        name: 'ReportOverview',
        component: () => import('@/views/report/overview.vue'),
        meta: { title: '运营概览', icon: 'TrendCharts', group: 'report' }
      },
      {
        path: 'report/orders',
        name: 'ReportOrders',
        component: () => import('@/views/report/orders.vue'),
        meta: { title: '订单报表', icon: 'Tickets', group: 'report' }
      },
      {
        path: 'report/security',
        name: 'ReportSecurity',
        component: () => import('@/views/report/security.vue'),
        meta: { title: '安全报表', icon: 'Lock', group: 'report' }
      },
      {
        path: 'report/finance',
        name: 'ReportFinance',
        component: () => import('@/views/report/finance.vue'),
        meta: { title: '运费报表', icon: 'Wallet', group: 'report' }
      },
      // Messages
      {
        path: 'message/inbox',
        name: 'MessageInbox',
        component: () => import('@/views/message/inbox.vue'),
        meta: { title: '站内信', icon: 'ChatDotRound', group: 'message' }
      },
      {
        path: 'message/records',
        name: 'MessageRecords',
        component: () => import('@/views/message/records.vue'),
        meta: { title: '通知历史', icon: 'Tickets', group: 'message' }
      },
      // System
      {
        path: 'system/config',
        name: 'SystemConfig',
        component: () => import('@/views/system/config.vue'),
        meta: { title: '配置管理', icon: 'Setting', group: 'system' }
      },
      {
        path: 'system/audit-log',
        name: 'SystemAuditLog',
        component: () => import('@/views/system/audit-log.vue'),
        meta: { title: '操作日志', icon: 'DocumentChecked', group: 'system' }
      },
      {
        path: 'system/health',
        name: 'SystemHealth',
        component: () => import('@/views/system/health.vue'),
        meta: { title: '系统健康', icon: 'FirstAidKit', group: 'system' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心', icon: 'UserFilled', group: 'system' }
      },
      // ====== Regulator ======
      {
        path: 'regulator/dashboard',
        name: 'RegulatorDashboard',
        component: () => import('@/views/regulator/dashboard.vue'),
        meta: { title: '安全监管', icon: 'DataAnalysis', group: 'regulator' }
      },
      // ====== Platform operator routes ======
      {
        path: 'platform/dashboard',
        name: 'PlatformDashboard',
        component: () => import('@/views/platform/dashboard.vue'),
        meta: { title: '平台驾驶舱', icon: 'DataAnalysis', group: 'platform' }
      },
      {
        path: 'platform/audit-pending',
        name: 'PlatformAuditPending',
        component: () => import('@/views/platform/audit-pending.vue'),
        meta: { title: '企业入驻审核', icon: 'Checked', group: 'platform' }
      },
      {
        path: 'platform/tenants',
        name: 'PlatformTenants',
        component: () => import('@/views/platform/tenants.vue'),
        meta: { title: '全平台企业', icon: 'OfficeBuilding', group: 'platform' }
      },
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '404', public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Navigation guard
let fetchingUser = false
router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 氢能储运平台` : '氢能储运平台'
  const token = localStorage.getItem('token')

  // Public routes or no token
  if (!to.meta.public && !token) {
    next('/login')
    return
  }
  if (to.path === '/login' && token) {
    const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
    next(userInfo.enterpriseType === 'PLATFORM' ? '/platform/dashboard' : '/dashboard')
    return
  }

  // If token exists but userInfo has no roleCode, decode from JWT
  if (token && !fetchingUser) {
    try {
      const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
      if (!userInfo.roleCode) {
        fetchingUser = true
        const parts = token.split('.')
        const payload = JSON.parse(atob(parts[1]))
        const newUserInfo = {
          id: payload.userId,
          username: payload.username,
          realName: payload.username,
          phone: '',
          status: 1,
          tenantId: payload.tenantId,
          roleId: null,
          roleCode: payload.roleCode || 'ADMIN',
          roleName: '',
          enterpriseType: payload.enterpriseType || ''
        }
        localStorage.setItem('userInfo', JSON.stringify(newUserInfo))
        fetchingUser = false
      }
    } catch (e) {
      fetchingUser = false
      console.warn('Failed to decode JWT:', e)
    }
  }

  // Role-based permission check
  if (token && to.meta.public !== true && to.path !== '/login') {
    try {
      const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
      const roleCode = userInfo.roleCode || 'ADMIN'
      const enterpriseType = userInfo.enterpriseType || ''
      // PLATFORM users: redirect /dashboard to /platform/dashboard
      if (enterpriseType === 'PLATFORM' && to.path === '/dashboard') {
        next('/platform/dashboard')
        return
      }
      // Non-PLATFORM users: redirect /platform/* to /dashboard
      if (enterpriseType !== 'PLATFORM' && to.path.startsWith('/platform/')) {
        next('/dashboard')
        return
      }
      if (!hasPermission(roleCode, to.path)) {
        next('/dashboard')
        return
      }
      if (!isVisibleForEnterprise(to.path, enterpriseType)) {
        next('/dashboard')
        return
      }
    } catch {
      // If userInfo parse fails, let them through (ADMIN fallback)
    }
  }

  next()
})

export default router
