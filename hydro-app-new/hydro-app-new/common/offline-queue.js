// 离线操作队列管理器
// 网络断开时自动缓存操作，恢复后自动重试
import request from '@/common/request.js'

const STORAGE_KEY = 'offline_queue'
const MAX_RETRY = 5

// 生成简单 ID
function uid() {
  return Date.now().toString(36) + Math.random().toString(36).substr(2, 5)
}

// 读取队列
function load() {
  try {
    return JSON.parse(uni.getStorageSync(STORAGE_KEY) || '[]')
  } catch { return [] }
}

// 持久化
function save(queue) {
  uni.setStorageSync(STORAGE_KEY, JSON.stringify(queue))
}

// 检查网络
function isOnline() {
  return new Promise((resolve) => {
    uni.getNetworkType({
      success: (r) => resolve(r.networkType !== 'none'),
      fail: () => resolve(true) // 无法判断时假设在线
    })
  })
}

var MAX_QUEUE = 50

// 入队
export function enqueue(item) {
  var queue = load()
  if (queue.length >= MAX_QUEUE) {
    queue.shift() // 丢弃最旧的条目
  }
  queue.push({
    id: uid(),
    url: item.url,
    params: item.params,
    label: item.label,
    orderNo: item.orderNo,
    retries: 0,
    createdAt: new Date().toISOString()
  })
  save(queue)
}

// 获取待处理列表
export function getPending() {
  return load()
}

// 获取待处理数量
export function getPendingCount() {
  return load().length
}

// 删除单项
export function remove(id) {
  var queue = load().filter(function(q) { return q.id !== id })
  save(queue)
}

// 清空队列
export function clearAll() {
  save([])
}

// 逐个重试队列
export async function flush(onProgress) {
  var queue = load()
  if (!queue.length) return

  var online = await isOnline()
  if (!online) return

  var remaining = []
  for (var i = 0; i < queue.length; i++) {
    var q = queue[i]
    if (onProgress) onProgress({ current: i + 1, total: queue.length, label: q.label })
    try {
      await request.post(q.url, null, { params: q.params })
      // 成功，不保留
    } catch {
      q.retries++
      if (q.retries < MAX_RETRY) {
        remaining.push(q)
      }
      // 超过最大重试次数，丢弃
    }
  }
  save(remaining)
}

// 监听网络恢复，自动重试
var _listenerActive = false
export function startAutoFlush(onComplete) {
  if (_listenerActive) return
  _listenerActive = true
  uni.onNetworkStatusChange(async function(res) {
    if (res.isConnected) {
      await flush()
      if (onComplete) onComplete()
    }
  })
}
