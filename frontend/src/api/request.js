import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'
import { clearAuth, getToken } from '../store/user'

// 统一请求封装：自动带 token，统一解包 { code, message, data }
const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (resp) => {
    // 文件流（导出 Excel）直接返回原始响应
    if (resp.config.responseType === 'blob') {
      return resp
    }
    const body = resp.data
    if (body && body.code !== undefined && body.code !== 200) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body ? body.data : null
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      clearAuth()
      ElMessage.warning('登录已过期，请重新登录')
      router.replace('/login')
    } else if (status === 403) {
      ElMessage.error(message || '当前角色无权访问该功能')
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default http
