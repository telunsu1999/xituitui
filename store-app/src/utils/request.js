import axios from 'axios'
import { showToast } from 'vant'

/**
 * 门店端 Axios 实例封装
 * - baseURL 为 /api/store（通过 vite proxy 转发到后端）
 * - 请求拦截器自动注入 Bearer mock-store-token
 * - 响应拦截器统一处理错误
 */
const request = axios.create({
  baseURL: '/api/store',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

/**
 * 请求拦截器 — 注入 Mock 门店管理员 Token
 */
request.interceptors.request.use(
  (config) => {
    config.headers['Authorization'] = 'Bearer mock-store-token'
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

/**
 * 响应拦截器 — 统一错误处理
 */
request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code !== undefined && body.code !== 0) {
      showToast(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response
  },
  (error) => {
    if (error.response) {
      const status = error.response.status
      const body = error.response.data
      const msg = (body && body.message) || getDefaultMessage(status)
      showToast(msg)
    } else if (error.code === 'ECONNABORTED') {
      showToast('请求超时，请检查网络')
    } else {
      showToast('网络异常，请稍后再试')
    }
    return Promise.reject(error)
  }
)

function getDefaultMessage(status) {
  const map = {
    400: '请求参数有误',
    401: '未登录或登录已过期',
    403: '没有权限',
    404: '请求的资源不存在',
    409: '操作冲突',
    500: '服务器繁忙，请稍后再试'
  }
  return map[status] || `请求失败 (${status})`
}

export default request
