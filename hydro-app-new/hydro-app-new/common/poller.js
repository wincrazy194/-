// 轮询工具 — 统一管理页面轮询，onShow 启动 / onHide 停止

/**
 * 创建轮询实例
 * @param {function} fn - 轮询回调
 * @param {number} interval - 间隔（秒），默认 30
 * @returns {object} { start, stop }
 */
export function createPoller(fn, interval) {
  var ms = (interval || 30) * 1000
  var timer = null

  function start() {
    stop()
    if (fn) fn()
    timer = setInterval(function () {
      if (!uni.getStorageSync('token')) return
      if (fn) fn()
    }, ms)
  }

  function stop() {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  return { start: start, stop: stop }
}
