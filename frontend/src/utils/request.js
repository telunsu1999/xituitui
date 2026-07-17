import axios from 'axios'
import { showToast } from 'vant'

/**
 * Axios 实例封装
 * - baseURL 指向后端 Spring Boot 服务
 * - 请求拦截器自动注入 Authorization 模拟 Token
 * - 响应拦截器统一处理错误，弹出 Toast 提示
 */
const request = axios.create({
  // 相对路径：dev 环境通过 vite proxy → localhost:8080
  // 生产环境通过 Nginx 代理 → user_api upstream
  baseURL: '',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

/**
 * 请求拦截器 — 注入 Mock Authorization Header
 */
request.interceptors.request.use(
  (config) => {
    // 模拟登录态 Token，确保后端权限校验畅通（当前后端无鉴权，预留）
    config.headers['Authorization'] = 'Bearer mock-token'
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
    // 后端统一响应格式 { code, message, data }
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
