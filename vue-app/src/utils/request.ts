import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { appConfig } from '@/config'

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 静默请求：失败时不弹出错误提示 */
    silent?: boolean
  }
}

const request: AxiosInstance = axios.create({
  baseURL: appConfig.apiBase,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求器
request.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    // 获取 token（sessionStorage 优先，回退 localStorage）
    const token = sessionStorage.getItem('token') || localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应器
request.interceptors.response.use(
  (response: AxiosResponse) => {
    const { data } = response
    
    // 如果响应成功，直接返回数据
    if (data.code === 200) {
      return data.data
    }
    
    // 处理业务错误（silent 时静默）
    if (!response.config.silent) {
      ElMessage.error({ message: data.message || '请求失败', grouping: true })
    }
    return Promise.reject(new Error(data.message || '请求失败'))
  },
  (error) => {
    // 处理 HTTP 错误
    const { response } = error
    const silent = error.config?.silent
    const requestUrl: string = error.config?.url || ''

    if (response) {
      const serverMessage = response.data?.message

      // 401：清除登录态并跳转登录页（登录接口本身、以及已在登录页时除外）
      if (response.status === 401) {
        if (!silent) ElMessage.error({ message: serverMessage || '登录已过期，请重新登录', grouping: true })
        sessionStorage.removeItem('token')
        localStorage.removeItem('token')
        if (!requestUrl.includes('/auth/login') && !window.location.pathname.includes('/login')) {
          window.location.href = appConfig.appBase + 'login'
        }
        return Promise.reject(error)
      }

      if (!silent) {
        let fallback = '网络请求错误'
        switch (response.status) {
          case 400:
            fallback = '请求参数错误'
            break
          case 403:
            fallback = '没有权限访问'
            break
          case 404:
            fallback = '请求的资源不存在'
            break
          case 500:
            fallback = response.headers['content-type']?.includes('text/plain')
              ? '后端服务未启动或无法连接'
              : '服务器内部错误'
            break
        }
        ElMessage.error({ message: serverMessage || fallback, grouping: true })
      }
    } else if (!silent) {
      ElMessage.error({ message: '网络连接失败，请检查网络', grouping: true })
    }

    return Promise.reject(error)
  }
)

// 封装 GET 请求
export function get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.get(url, config) as Promise<T>
}

// 封装 POST 请求
export function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return request.post(url, data, config) as Promise<T>
}

// 封装 PUT 请求
export function put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return request.put(url, data, config) as Promise<T>
}

// 封装 DELETE 请求
export function del<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.delete(url, config) as Promise<T>
}

// 重写 request 对象的方法类型，使其返回正确的类型
interface TypedRequest {
  get<T>(url: string, config?: AxiosRequestConfig): Promise<T>
  post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  delete<T>(url: string, config?: AxiosRequestConfig): Promise<T>
}

export default request as TypedRequest
