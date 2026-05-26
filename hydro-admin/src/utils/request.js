import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// Request interceptor
request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// Response interceptor
request.interceptors.response.use(
  response => {
    // 二进制响应（blob/arraybuffer）直接透传，不校验 JSON code
    const isBinary = response.config?.responseType === 'blob' || response.config?.responseType === 'arraybuffer'
    if (isBinary) return response

    const res = response.data
    if (res.code !== 200) {
      if (res.code === 401) {
        const token = localStorage.getItem('token')
        if (token) {
          // Token expired: show message + clear + redirect
          ElMessage.error(res.msg || '登录已过期，请重新登录')
          localStorage.removeItem('token')
          router.push('/login')
        } else if (window.location.hash.includes('/login') || window.location.pathname.includes('/login')) {
          // Login attempted: show backend error (e.g. "account does not exist")
          ElMessage.error(res.msg || '登录失败')
        }
        // Otherwise: no token, not on login page → silently ignore (page load before auth)
      } else {
        ElMessage.error(res.msg || '请求失败')
      }
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res
  },
  error => {
    // HTTP error (network level, Spring Security filter)
    const token = localStorage.getItem('token')
    if (error.response?.status === 401) {
      // Only show token-expired popup if user was previously logged in
      if (token) {
        ElMessage.error('登录已过期，请重新登录')
        localStorage.removeItem('token')
        router.push('/login')
      }
    } else {
      ElMessage.error(error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request
