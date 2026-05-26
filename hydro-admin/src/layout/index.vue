<template>
  <div class="layout">
    <!-- Sidebar -->
    <el-aside :width="isCollapse ? '64px' : '240px'" class="aside">
      <div class="logo" @click="goHome">
        <svg class="logo-icon" viewBox="0 0 24 24" fill="currentColor">
          <path d="M6 3a2 2 0 0 0-2 2v16h10v-7.5h1.5v5a2.5 2.5 0 0 0 5 0V9c0-.69-.28-1.32-.73-1.77l.01-.01l-3.72-3.72L15 4.56l2.11 2.11c-.94.36-1.61 1.26-1.61 2.33a2.5 2.5 0 0 0 2.5 2.5c.36 0 .69-.08 1-.21v7.21c0 .55-.45 1-1 1s-1-.45-1-1V14a2 2 0 0 0-2-2h-1V5a2 2 0 0 0-2-2zm0 4h2v4h2V7h2v10h-2v-4H8v4H6zm12 1c.55 0 1 .45 1 1s-.45 1-1 1s-1-.45-1-1s.45-1 1-1"/>
        </svg>
        <transition name="fade-text">
          <span v-show="!isCollapse" class="logo-text">氢储运管理平台</span>
        </transition>
      </div>
      <div class="menu-container">
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          router
          :collapse-transition="false"
        >
          <!-- ====== Platform Operator Menu ====== -->
          <template v-if="isPlatform">
            <div class="menu-group-title" v-show="!isCollapse">运营管理</div>
            <el-menu-item index="/platform/dashboard">
              <el-icon><DataAnalysis /></el-icon>
              <template #title>数据总览</template>
            </el-menu-item>
            <el-menu-item index="/platform/audit-pending">
              <el-icon><Checked /></el-icon>
              <template #title>企业入驻审核</template>
            </el-menu-item>
            <el-menu-item index="/platform/tenants">
              <el-icon><OfficeBuilding /></el-icon>
              <template #title>全平台企业</template>
            </el-menu-item>
          </template>

          <!-- ====== Regulator Menu ====== -->
          <template v-else-if="isRegulator">
            <div class="menu-group-title" v-show="!isCollapse">监管工作台</div>
            <el-menu-item index="/regulator/dashboard">
              <el-icon><DataAnalysis /></el-icon>
              <template #title>安全监管驾驶舱</template>
            </el-menu-item>
            <el-menu-item v-if="hasPath('/message/inbox')" index="/message/inbox">
              <el-icon><ChatDotRound /></el-icon>
              <template #title>站内信</template>
            </el-menu-item>
            <el-menu-item v-if="hasPath('/message/records')" index="/message/records">
              <el-icon><Tickets /></el-icon>
              <template #title>通知历史</template>
            </el-menu-item>
            <el-menu-item v-if="hasPath('/profile')" index="/profile">
              <el-icon><UserFilled /></el-icon>
              <template #title>个人中心</template>
            </el-menu-item>
          </template>

          <!-- ====== Business Menu ====== -->
          <template v-else>
          <div class="menu-group-title" v-show="!isCollapse">核心驾驶舱</div>
          <el-menu-item index="/dashboard">
            <el-icon><Odometer /></el-icon>
            <template #title>数据驾驶舱</template>
          </el-menu-item>

          <div class="menu-group-title" v-show="!isCollapse">业务模块</div>
          <el-sub-menu v-if="hasAnyChild(['/resource/company','/resource/vehicle','/resource/tank','/resource/facility','/resource/personnel','/resource/inspection'])" index="resource">
            <template #title>
              <el-icon><OfficeBuilding /></el-icon>
              <span>资源管理</span>
            </template>
            <el-menu-item v-if="hasPath('/resource/company')" index="/resource/company">企业信息</el-menu-item>
            <el-menu-item v-if="hasPath('/resource/vehicle')" index="/resource/vehicle">车辆管理</el-menu-item>
            <el-menu-item v-if="hasPath('/resource/tank')" index="/resource/tank">储罐管理</el-menu-item>
            <el-menu-item v-if="hasPath('/resource/facility')" index="/resource/facility">储氢设施</el-menu-item>
            <el-menu-item v-if="hasPath('/resource/personnel')" index="/resource/personnel">人员管理</el-menu-item>
            <el-menu-item v-if="hasPath('/resource/inspection')" index="/resource/inspection">检验提醒</el-menu-item>
          </el-sub-menu>

          <el-sub-menu v-if="hasAnyChild(['/market/publish','/market/hall','/market/my-demands','/market/my-bids','/market/drafts'])" index="market">
            <template #title>
              <el-icon><Shop /></el-icon>
              <span>供需匹配</span>
            </template>
            <el-menu-item v-if="hasPath('/market/publish')" index="/market/publish">发布需求</el-menu-item>
            <el-menu-item v-if="hasPath('/market/hall')" index="/market/hall">市场大厅</el-menu-item>
            <el-menu-item v-if="hasPath('/market/my-demands')" index="/market/my-demands">我的需求</el-menu-item>
            <el-menu-item v-if="hasPath('/market/my-bids')" index="/market/my-bids">我的报价</el-menu-item>
            <el-menu-item v-if="hasPath('/market/drafts')" index="/market/drafts">我的草稿</el-menu-item>
          </el-sub-menu>

          <el-sub-menu v-if="hasAnyChild(['/order/list','/order/my-tasks','/order/warehouse'])" index="order">
            <template #title>
              <el-icon><List /></el-icon>
              <span>订单中心</span>
            </template>
            <el-menu-item v-if="hasPath('/order/list')" index="/order/list">订单列表</el-menu-item>
            <el-menu-item v-if="hasPath('/order/my-tasks')" index="/order/my-tasks">我的任务</el-menu-item>
            <el-menu-item v-if="hasPath('/order/warehouse')" index="/order/warehouse">仓管待办</el-menu-item>
          </el-sub-menu>

          <el-sub-menu v-if="hasAnyChild(['/monitor/vehicle','/monitor/facility','/monitor/bog','/monitor/alarm','/monitor/alarm-rule'])" index="monitor">
            <template #title>
              <el-icon><Monitor /></el-icon>
              <span>车联网监控</span>
            </template>
            <el-menu-item v-if="hasPath('/monitor/vehicle')" index="/monitor/vehicle">车辆监控</el-menu-item>
            <el-menu-item v-if="hasPath('/monitor/facility')" index="/monitor/facility">设施监控</el-menu-item>
            <el-menu-item v-if="hasPath('/monitor/bog')" index="/monitor/bog">BOG风险预警</el-menu-item>
            <el-menu-item v-if="hasPath('/monitor/alarm')" index="/monitor/alarm">告警管理</el-menu-item>
            <el-menu-item v-if="hasPath('/monitor/alarm-rule')" index="/monitor/alarm-rule">告警规则</el-menu-item>
          </el-sub-menu>

          <div class="menu-group-title" v-show="!isCollapse">安全评估</div>
          <el-sub-menu v-if="hasAnyChild(['/report/overview','/report/orders','/report/security','/report/finance'])" index="report">
            <template #title>
              <el-icon><TrendCharts /></el-icon>
              <span>可视化分析</span>
            </template>
            <el-menu-item v-if="hasPath('/report/overview')" index="/report/overview">运营概览</el-menu-item>
            <el-menu-item v-if="hasPath('/report/orders')" index="/report/orders">订单报表</el-menu-item>
            <el-menu-item v-if="hasPath('/report/security')" index="/report/security">安全报表</el-menu-item>
            <el-menu-item v-if="hasPath('/report/finance')" index="/report/finance">运费报表</el-menu-item>
          </el-sub-menu>

          <el-sub-menu v-if="hasAnyChild(['/message/inbox','/message/records'])" index="message">
            <template #title>
              <el-icon><ChatDotRound /></el-icon>
              <span>消息中心</span>
            </template>
            <el-menu-item v-if="hasPath('/message/inbox')" index="/message/inbox">站内信</el-menu-item>
            <el-menu-item v-if="hasPath('/message/records')" index="/message/records">通知历史</el-menu-item>
          </el-sub-menu>

          <el-sub-menu v-if="hasAnyChild(['/system/config','/system/audit-log','/system/health','/profile'])" index="system">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>系统管理</span>
            </template>
            <el-menu-item v-if="hasPath('/system/config')" index="/system/config">配置管理</el-menu-item>
            <el-menu-item v-if="hasPath('/system/audit-log')" index="/system/audit-log">操作日志</el-menu-item>
            <el-menu-item v-if="hasPath('/system/health')" index="/system/health">系统健康</el-menu-item>
            <el-menu-item v-if="hasPath('/profile')" index="/profile">个人中心</el-menu-item>
          </el-sub-menu>
          </template>
        </el-menu>
      </div>
    </el-aside>

    <!-- Main content -->
    <el-container class="main-container">
      <el-header class="header">
        <div class="header-left">
          <div class="collapse-btn" @click="isCollapse = !isCollapse">
            <el-icon :size="18"><Fold v-if="!isCollapse" /><Expand v-else /></el-icon>
          </div>
          <div class="brand-bar">
            <span class="brand-name">Hydrogen Hub</span>
            <span class="brand-divider"></span>
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item v-if="currentRoute">{{ currentRoute.meta?.title }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
        </div>
        <div class="header-right">
          <span class="system-time">{{ currentTime }}</span>
          <div class="header-divider"></div>
          <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="header-badge">
            <el-icon :size="18" class="icon-btn" @click="$router.push('/message/inbox')">
              <Bell />
            </el-icon>
          </el-badge>
          <el-dropdown @command="handleCommand" trigger="click">
            <span class="user-info">
              <el-avatar :size="32" class="user-avatar">{{ userName?.[0] || 'A' }}</el-avatar>
              <div class="user-detail">
                <span class="user-name">{{ userName }}</span>
                <span class="user-role">{{ userRoleLabel }}</span>
              </div>
              <el-icon class="arrow"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPermission, ROLE_LABELS, isVisibleForEnterprise } from '@/config/permissions'
import {
  Odometer, OfficeBuilding, Shop, List, Monitor, TrendCharts,
  ChatDotRound, Setting, Fold, Expand, Bell, ArrowDown, DataAnalysis, Checked
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const userName = computed(() => userStore.userInfo?.username || 'Admin')
const userRoleCode = computed(() => userStore.userInfo?.roleCode || 'ADMIN')
const userRoleLabel = computed(() => ROLE_LABELS[userRoleCode.value] || userRoleCode.value)
const isPlatform = computed(() => userStore.userInfo?.enterpriseType === 'PLATFORM')
const isRegulator = computed(() => userStore.userInfo?.roleCode === 'REGULATOR')
const currentRoute = computed(() => route.matched.find(r => r.meta?.title))
function goHome() { router.push(isPlatform.value ? '/platform/dashboard' : '/dashboard') }
const activeMenu = computed(() => route.path)

// 消息未读数
const unreadCount = ref(0)
let unreadTimer = null
async function fetchUnreadCount() {
  const userId = userStore.userInfo?.id
  if (!userId) return
  try {
    const res = await request.get('/notification/in-app/unread-count', { params: { userId } })
    unreadCount.value = res.data ?? 0
  } catch {
    unreadCount.value = 0
  }
}

const enterpriseType = computed(() => userStore.userInfo?.enterpriseType || '')

// 检查路径是否对当前角色+企业类型可见
function hasPath(path) {
  return hasPermission(userRoleCode.value, path) && isVisibleForEnterprise(path, enterpriseType.value)
}

// 检查子菜单是否至少有一项可见
function hasAnyChild(paths) { return paths.some(hasPath) }

// 实时时钟
const currentTime = ref('')
let timeInterval = null
function updateTime() {
  const now = new Date()
  const pad = n => String(n).padStart(2, '0')
  currentTime.value = `${now.getFullYear()}-${pad(now.getMonth()+1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}
onMounted(() => {
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
  fetchUnreadCount()
  unreadTimer = setInterval(fetchUnreadCount, 60000)
})
onUnmounted(() => {
  if (timeInterval) clearInterval(timeInterval)
  if (unreadTimer) clearInterval(unreadTimer)
})

function handleCommand(cmd) {
  if (cmd === 'logout') {
    ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' }).then(() => {
      userStore.logout()
      router.push('/login')
    }).catch(() => {})
  } else if (cmd === 'profile') {
    router.push('/profile')
  }
}
</script>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  background: #020617;
}

/* ========== Sidebar ========== */
.aside {
  background: rgba(15, 23, 42, 0.5);
  border-right: 1px solid rgba(51, 65, 85, 0.5);
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}

.logo {
  height: 56px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  cursor: pointer;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  background: rgba(30, 41, 59, 0.4);
}

.logo-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: -0.5px;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(59, 130, 246, 0.3);
}

.logo-text {
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.menu-container {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 16px 12px;
}

.menu-container::-webkit-scrollbar {
  width: 3px;
}
.menu-container::-webkit-scrollbar-thumb {
  background: #334155;
  border-radius: 3px;
}
.menu-container::-webkit-scrollbar-track {
  background: transparent;
}

.menu-group-title {
  font-size: 11px;
  font-weight: 700;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  padding: 4px 12px 6px;
  margin-top: 4px;
}

/* ========== Element Plus Menu Override ========== */
:deep(.el-menu) {
  background: transparent !important;
  border-right: none !important;
}

:deep(.el-menu--collapse) {
  width: 64px;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  height: 42px !important;
  line-height: 42px !important;
  margin: 2px 0;
  border-radius: 8px;
  color: #94a3b8 !important;
  font-size: 13.5px;
  transition: all 0.2s ease;
}

:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  background: rgba(59, 130, 246, 0.1) !important;
  color: #e2e8f0 !important;
}

:deep(.el-menu-item.is-active) {
  background: rgba(37, 99, 235, 0.1) !important;
  color: #60a5fa !important;
  border: 1px solid rgba(37, 99, 235, 0.2);
  font-weight: 500;
}

:deep(.el-menu-item.is-active .el-icon) {
  color: #60a5fa;
}

:deep(.el-menu-item .el-icon),
:deep(.el-sub-menu__title .el-icon) {
  color: #94a3b8;
  transition: color 0.2s ease;
}

:deep(.el-menu-item:hover .el-icon),
:deep(.el-sub-menu__title:hover .el-icon) {
  color: #e2e8f0;
}

:deep(.el-sub-menu__icon-arrow) {
  color: #64748b !important;
  transition: transform 0.2s ease;
}

:deep(.el-sub-menu.is-opened .el-sub-menu__title) {
  color: #e2e8f0 !important;
}

:deep(.el-sub-menu.is-opened .el-sub-menu__icon-arrow) {
  color: #60a5fa !important;
}

/* ========== Main Container ========== */
.main-container {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

/* ========== Header ========== */
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(15, 23, 42, 0.8);
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  padding: 0 24px;
  height: 56px;
  backdrop-filter: blur(12px);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.2s ease;
}

.collapse-btn:hover {
  background: rgba(59, 130, 246, 0.1);
  color: #60a5fa;
}

.brand-bar {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.02em;
  white-space: nowrap;
}

.brand-divider {
  width: 1px;
  height: 20px;
  background: #334155;
  flex-shrink: 0;
}

:deep(.el-breadcrumb__item) {
  font-size: 13px;
}

:deep(.el-breadcrumb__inner a),
:deep(.el-breadcrumb__inner.is-link) {
  color: #64748b !important;
  transition: color 0.2s;
}

:deep(.el-breadcrumb__inner a:hover),
:deep(.el-breadcrumb__inner.is-link:hover) {
  color: #60a5fa !important;
}

:deep(.el-breadcrumb__separator) {
  color: #334155 !important;
}

:deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: #e2e8f0 !important;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.system-time {
  font-size: 12px;
  color: #60a5fa;
  font-family: 'JetBrains Mono', 'Courier New', monospace;
  letter-spacing: 0.02em;
}

.header-divider {
  width: 1px;
  height: 20px;
  background: #334155;
}

.icon-btn {
  cursor: pointer;
  color: #64748b;
  transition: color 0.2s;
}

.icon-btn:hover {
  color: #e2e8f0;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background 0.2s;
}

.user-info:hover {
  background: rgba(255, 255, 255, 0.03);
}

.user-avatar {
  background: linear-gradient(135deg, #3b82f6, #1d4ed8) !important;
  font-size: 13px;
  font-weight: 600;
  border: 1px solid rgba(59, 130, 246, 0.4);
}

.user-detail {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.user-name {
  font-size: 13px;
  color: #fff;
  font-weight: 500;
}

.user-role {
  font-size: 10.5px;
  color: #64748b;
}

.arrow {
  color: #64748b;
  font-size: 12px;
}

/* ========== Main Content ========== */
.main {
  background: #020617;
  min-height: calc(100vh - 56px);
  padding: 20px;
}

/* ========== Transitions ========== */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.fade-text-enter-active,
.fade-text-leave-active {
  transition: opacity 0.2s ease;
}
.fade-text-enter-from,
.fade-text-leave-to {
  opacity: 0;
}
</style>
