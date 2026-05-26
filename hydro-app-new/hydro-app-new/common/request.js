// H5 开发模式：Vite 代理 /api → localhost:8080
// App 真机：连接电脑 WiFi 后自动检测或手动输入
// #ifdef H5
const BASE = '/api'
// #endif
// #ifdef APP-PLUS
var BASE = uni.getStorageSync('api_base') || 'http://10.0.2.2:8080/api'
// #endif

function request(options) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    const header = {}
    if (token) header['Authorization'] = 'Bearer ' + token
    if (options.headers) Object.assign(header, options.headers)

    let url = BASE + options.url
    // query params → append to URL
    if (options.params) {
      const qs = Object.entries(options.params).map(([k,v]) => k + '=' + encodeURIComponent(v)).join('&')
      url += '?' + qs
    }

    uni.request({
      url,
      method: options.method || 'GET',
      data: options.data || undefined,
      header,
      success: (res) => {
        const data = res.data
        if (data.code !== 200) {
          if (data.code === 401) {
            const tk = uni.getStorageSync('token')
            if (tk) {
              uni.showToast({ title: '登录已过期', icon: 'none' })
              uni.removeStorageSync('token')
              uni.removeStorageSync('userInfo')
              uni.reLaunch({ url: '/pages/login/index' })
            }
            // 无 token 时（已在登录页），静默忽略 401
          } else {
            uni.showToast({ title: data.msg || '请求失败', icon: 'none' })
          }
          reject(new Error(data.msg || 'error'))
        } else {
          resolve(data)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络异常', icon: 'none' })
        reject(err)
      }
    })
  })
}

request.get = (url, opts) => request({ ...opts, url, method: 'GET' })
request.post = (url, data, opts) => request({ ...opts, url, method: 'POST', data, params: opts?.params })
request.put = (url, data, opts) => request({ ...opts, url, method: 'PUT', data, params: opts?.params })
request.delete = (url, opts) => request({ ...opts, url, method: 'DELETE', params: opts?.params })

export { BASE }
export default request
