import axios from 'axios'
import { showToast } from 'vant'

const request = axios.create({
  baseURL: '/api/store',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
  } else {
    config.headers['Authorization'] = 'Bearer mock-store-token'
  }
  return config
}, (error) => Promise.reject(error))

request.interceptors.response.use((response) => {
  const body = response.data
  if (body && body.code !== undefined && body.code !== 0) {
    showToast(body.message || '请求失败')
    return Promise.reject(new Error(body.message || '请求失败'))
  }
  return response
}, (error) => {
  if (error.response) {
    if (error.response.status === 401) {
      localStorage.removeItem('token')
      window.location.hash = '#/login'
      showToast('登录已过期，请重新登录')
    } else {
      const body = error.response.data
      const msg = (body && body.message) || getDefaultMessage(error.response.status)
      showToast(msg)
    }
  } else if (error.code === 'ECONNABORTED') {
    showToast('请求超时')
  } else {
    showToast('网络异常')
  }
  return Promise.reject(error)
})

function getDefaultMessage(s) {
  const m = { 400:'请求参数有误', 401:'未登录', 403:'没有权限', 404:'资源不存在', 409:'操作冲突', 500:'服务器繁忙' }
  return m[s] || `请求失败 (${s})`
}

export default request
