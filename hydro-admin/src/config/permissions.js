/**
 * 角色菜单权限配置
 *
 * 根据角色控制侧边栏菜单显示和路由访问。
 * ADMIN 拥有全部权限，其他角色仅展示白名单路径。
 */

// 各角色可访问的路径白名单
export const ROLE_PERMISSIONS = {
  ADMIN: null, // null 表示全部权限

  DISPATCHER: [
    '/dashboard',
    // 资源管理 — 运力管理
    '/resource/vehicle', '/resource/tank', '/resource/personnel', '/resource/facility', '/resource/inspection',
    // 订单中心
    '/order/list', '/order/my-tasks', '/order/warehouse', '/order/detail', '/order/route-plan',
    // 车联网监控
    '/monitor/vehicle', '/monitor/facility', '/monitor/bog',
    '/monitor/alarm', '/monitor/alarm-rule',
    // 可视化分析
    '/report/overview', '/report/orders', '/report/security', '/report/finance',
    // 消息中心
    '/message/inbox', '/message/records',
    // 供需匹配
    '/market/publish', '/market/hall', '/market/my-demands', '/market/my-bids', '/market/drafts', '/market/demand',
    '/profile'
  ],

  DRIVER: [
    '/dashboard',
    '/order/my-tasks',
    '/message/inbox', '/message/records',
    '/resource/inspection',
    '/profile'
  ],

  CARRIER_ADMIN: [
    '/dashboard',
    // 资源管理
    '/resource/vehicle', '/resource/tank', '/resource/facility', '/resource/personnel', '/resource/inspection',
    // 供需匹配
    '/market/publish', '/market/hall', '/market/my-demands', '/market/my-bids', '/market/drafts', '/market/demand',
    // 订单中心
    '/order/list', '/order/detail', '/order/route-plan', '/order/my-tasks', '/order/warehouse',
    // 车联网监控
    '/monitor/vehicle', '/monitor/facility', '/monitor/bog', '/monitor/alarm', '/monitor/alarm-rule',
    // 可视化分析
    '/report/overview', '/report/finance',
    // 消息中心
    '/message/inbox', '/message/records',
    '/profile'
  ],

  SUPER_ADMIN: null, // 平台运营官 - 全部权限（同 ADMIN）

  STORAGE_ADMIN: [
    '/dashboard',
    // 资源管理
    '/resource/tank', '/resource/facility', '/resource/personnel', '/resource/inspection',
    // 运输市场 — 发布出库需求
    '/market/publish', '/market/hall', '/market/my-demands', '/market/demand',
    // 订单中心
    '/order/list', '/order/detail', '/order/route-plan', '/order/warehouse',
    // 设施监控
    '/monitor/facility', '/monitor/alarm',
    // 消息
    '/message/inbox', '/message/records',
    '/profile'
  ],

  REGULATOR: [
    '/regulator/dashboard',
    '/message/inbox', '/message/records',
    '/profile'
  ],

  STATION_OPERATOR: [
    '/dashboard',
    // 站内设施管理
    '/resource/facility', '/resource/inspection',
    // 运输市场 — 发布补货需求
    '/market/publish', '/market/hall', '/market/my-demands', '/market/demand',
    // 订单中心 — 我收货的
    '/order/list', '/order/detail', '/order/route-plan',
    // 设施监控
    '/monitor/facility', '/monitor/alarm',
    // 消息
    '/message/inbox', '/message/records',
    '/profile'
  ]
}

/**
 * 检查角色是否有路径访问权限
 * @param {string} roleCode - 角色编码
 * @param {string} path - 路径
 * @returns {boolean}
 */
export function hasPermission(roleCode, path) {
  const whitelist = ROLE_PERMISSIONS[roleCode]
  if (!whitelist) return true // ADMIN 或未知角色全部放行
  return whitelist.some(p => path === p || path.startsWith(p + '/'))
}

/**
 * 获取角色可见的菜单路径集合
 * @param {string} roleCode
 * @returns {Set<string>}
 */
export function getMenuPaths(roleCode) {
  const whitelist = ROLE_PERMISSIONS[roleCode]
  if (!whitelist) return new Set() // 全部返回，前端不做过滤
  return new Set(whitelist)
}

/**
 * 角色显示标签映射
 */
export const ROLE_LABELS = {
  ADMIN: '系统管理员',
  SUPER_ADMIN: '平台运营官',
  DISPATCHER: '调度员',
  DRIVER: '驾驶员',
  CARRIER_ADMIN: '承运管理员',
  STORAGE_ADMIN: '仓储管理员',
  REGULATOR: '监管人员',
  STATION_OPERATOR: '加氢站操作员'
}

/**
 * 企业类型 → 菜单可见性过滤
 * 按 PRD Table 39：不同企业类型看到不同的资源/市场/订单模块
 * INTEGRATED 和 PLATFORM 不在此列（全部可见）
 */
const ENTERPRISE_MENU_HIDDEN = {
  STORAGE_PROVIDER: [
    '/resource/vehicle',          // 仓储方无车辆
    '/market/my-bids', '/market/drafts', // 仓储方不报价
    '/order/my-tasks', '/order/warehouse', // 仓储方无任务/仓管
    '/monitor/vehicle'            // 仓储方无车载监控
  ],
  TRANSPORT_PROVIDER: [
    '/resource/facility',         // 运输方无固定设施
    '/market/publish', '/market/my-demands', // 运输方不发布需求
    '/monitor/facility'           // 运输方无设施监控
  ],
  REFUELING_STATION: [
    '/resource/vehicle', '/resource/tank', '/resource/personnel', // 加氢站无车辆/罐体
    '/market/my-bids', '/market/drafts',  // 加氢站不报价
    '/order/my-tasks', '/order/warehouse', // 加氢站无任务
    '/monitor/vehicle'            // 加氢站无车载监控
  ],
  HYDROGEN_PLANT: [
    '/resource/vehicle', '/resource/tank', '/resource/facility',
    '/market/publish', '/market/hall', '/market/my-demands', '/market/my-bids', '/market/drafts', '/market/demand',
    '/order/list', '/order/detail', '/order/route-plan', '/order/my-tasks', '/order/warehouse',
    '/monitor/vehicle', '/monitor/facility', '/monitor/bog', '/monitor/alarm', '/monitor/alarm-rule'
  ]
}

/**
 * 检查路径对企业类型是否可见
 * @param {string} path
 * @param {string} enterpriseType
 * @returns {boolean}
 */
export function isVisibleForEnterprise(path, enterpriseType) {
  if (!enterpriseType) return true
  const hidden = ENTERPRISE_MENU_HIDDEN[enterpriseType]
  if (!hidden) return true
  return !hidden.some(p => path === p || path.startsWith(p + '/'))
}
