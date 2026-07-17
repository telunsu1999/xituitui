import axios from 'axios'
import { showToast } from 'vant'

const request = axios.create({
  baseURL: '',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

/** 请求拦截器：优先使用真实 JWT，降级使用 mock-token */
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
  } else {
    config.headers['Authorization'] = 'Bearer mock-token'
  }
  return config
}, (error) => Promise.reject(error))

/** 响应拦截器 */
request.interceptors.response.use((response) => {
  const body = response.data
  if (body && body.code !== undefined && body.code !== 0) {
    showToast(body.message || '请求失败')
    return Promise.reject(new Error(body.message || '请求失败'))
  }
  return response
}, (error) => {
  if (error.response) {
    const status = error.response.status
    if (status === 401) {
      localStorage.removeItem('token')
      window.location.hash = '#/login'
      showToast('登录已过期，请重新登录')
    } else {
      const body = error.response.data
      const msg = (body && body.message) || getDefaultMessage(status)
      showToast(msg)
    }
  } else if (error.code === 'ECONNABORTED') {
    showToast('请求超时，请检查网络')
  } else {
    showToast('网络异常，请稍后再试')
  }
  return Promise.reject(error)
})

function getDefaultMessage(status) {
  const map = { 400: '请求参数有误', 401: '未登录或登录已过期', 403: '没有权限', 404: '请求的资源不存在', 409: '操作冲突', 500: '服务器繁忙，请稍后再试' }
  return map[status] || `请求失败 (${status})`
}

export default request
