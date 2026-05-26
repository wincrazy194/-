// 角色定义
export const ROLES = {
  DRIVER:           { label: '驾驶员',      workspace: 'driver' },
  STORAGE_ADMIN:    { label: '仓储管理员',  workspace: 'warehouse' },
  DISPATCHER:       { label: '调度员',      workspace: 'dispatcher' },
  CARRIER_ADMIN:    { label: '承运管理员',  workspace: 'dispatcher' },
  ADMIN:            { label: '系统管理员',  workspace: 'warehouse' },
  REFUELING_STATION:{ label: '加氢站操作员',workspace: 'warehouse' }
}

// 各工作台对应的 Tab 配置
export const WORKSPACE_TABS = {
  driver: [
    { text: '任务', icon: 'task', path: '/pages/tasks/index' },
    { text: '车辆', icon: 'vehicle', path: '/pages/vehicle/index' },
    { text: '预警', icon: 'alert', path: '/pages/alerts/index' },
    { text: '我的', icon: 'profile', path: '/pages/profile/index' }
  ],
  warehouse: [
    { text: '待办', icon: 'warehouse', path: '/pages/warehouse/index' },
    { text: '设施', icon: 'facility', path: '/pages/facility/index' },
    { text: '预警', icon: 'alert', path: '/pages/alerts/index' },
    { text: '我的', icon: 'profile', path: '/pages/profile/index' }
  ],
  dispatcher: [
    { text: '预警', icon: 'alert', path: '/pages/alerts/index' },
    { text: '车辆', icon: 'vehicle', path: '/pages/vehicle/index' },
    { text: '我的', icon: 'profile', path: '/pages/profile/index' }
  ]
}

// 各工作台登录后的首页
export const WORKSPACE_HOME = {
  driver:     '/pages/tasks/index',
  warehouse:  '/pages/warehouse/index',
  dispatcher: '/pages/alerts/index'
}

// 获取当前用户信息（含角色）
import { getUserInfo } from '@/common/jwt.js'
export { getUserInfo }

// 获取当前用户 ID
export function getUserId() {
  return getUserInfo().id || ''
}

// 获取当前角色 code
export function getRoleCode() {
  return getUserInfo().roleCode || ''
}

// 获取当前工作台类型
export function getWorkspace() {
  const rc = getRoleCode()
  const role = ROLES[rc]
  return role ? role.workspace : 'driver'
}

// 获取当前角色的 Tab 配置
export function getTabs() {
  return WORKSPACE_TABS[getWorkspace()] || WORKSPACE_TABS.driver
}

// 获取登录后的首页路由
export function getHomePath() {
  return WORKSPACE_HOME[getWorkspace()] || '/pages/tasks/index'
}

// 根据当前页面路径判断 Tab 索引
export function getTabIndex(tabs, currentPath) {
  const idx = tabs.findIndex(t => currentPath.startsWith(t.path))
  return idx >= 0 ? idx : 0
}
