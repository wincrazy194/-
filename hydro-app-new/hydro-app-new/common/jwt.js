// JWT 解析工具 — uni-app 兼容（含 base64 polyfill）

/**
 * 解析 JWT token 的 payload 部分
 * @param {string} token - JWT 字符串 (header.payload.signature)
 * @returns {object} 解析后的 payload 对象，失败返回 null
 */
export function parseToken(token) {
  if (!token) return null
  try {
    var parts = token.split('.')
    if (parts.length < 2) return null
    var b64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    var json = base64Decode(b64)
    return JSON.parse(json)
  } catch (e) {
    return null
  }
}

/**
 * 从 token 中提取用户信息并写入本地存储
 * @param {string} token - JWT 字符串
 * @returns {object|null} 用户信息对象，失败返回 null
 */
export function saveUserInfo(token) {
  var p = parseToken(token)
  if (!p) return null
  var prev = {}
  try { prev = JSON.parse(uni.getStorageSync('userInfo') || '{}') } catch (e) {}
  var info = {
    id: p.userId,
    username: p.username,
    realName: p.username,
    phone: prev.phone || '',
    avatar: prev.avatar || '',
    status: 1,
    tenantId: p.tenantId,
    roleId: null,
    roleCode: p.roleCode || 'DRIVER',
    roleName: '',
    enterpriseType: p.enterpriseType || ''
  }
  uni.setStorageSync('userInfo', JSON.stringify(info))
  return info
}

/**
 * 读取已存储的用户信息
 * @returns {object}
 */
export function getUserInfo() {
  try {
    return JSON.parse(uni.getStorageSync('userInfo') || '{}')
  } catch (e) {
    return {}
  }
}

// ---- 内部 ----

function base64Decode(b64) {
  try {
    return atob(b64)
  } catch (e) {
    return base64Polyfill(b64)
  }
}

function base64Polyfill(str) {
  var chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/='
  var clean = str.replace(/[^A-Za-z0-9\+\/\=]/g, '')
  var result = ''
  for (var i = 0; i < clean.length; i += 4) {
    var a = chars.indexOf(clean[i])
    var b = chars.indexOf(clean[i + 1])
    var c = chars.indexOf(clean[i + 2])
    var d = chars.indexOf(clean[i + 3])
    result += String.fromCharCode((a << 2) | (b >> 4))
    if (c !== 64) result += String.fromCharCode(((b & 15) << 4) | (c >> 2))
    if (d !== 64) result += String.fromCharCode(((c & 3) << 6) | d)
  }
  return result
}
