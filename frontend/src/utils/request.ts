/**
 * axios 封装（docs/04 v1.2）：
 * - baseURL /api，自动带 Bearer token
 * - v1.2 起业务错误返回语义化 HTTP 状态码：4xx/5xx 走 axios 错误分支，
 *   这里统一解析 body 里的 code/msg 再回调给调用方
 * - 401（未登录/token 失效/账号禁用）：清 token 跳登录
 * - 其余错误：toast msg（页面也可自持处理，返回 rejected promise）
 */
import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearToken } from './token'
import type { ApiResult } from '@/types/auth'

const instance = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

instance.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

instance.interceptors.response.use(
  (response) => {
    // HTTP 2xx：统一体里 code 非 0 属异常（v1.2 后理论上不存在，兜底）
    const body = response.data as ApiResult
    if (body && typeof body.code === 'number' && body.code !== 0) {
      ElMessage.error(body.msg || '操作失败')
      return Promise.reject(new ApiBusinessError(body.code, body.msg))
    }
    return response
  },
  (error: AxiosError<ApiResult>) => {
    const body = error.response?.data
    const status = error.response?.status

    if (status === 401 && (body?.code === 20001 || body?.code === 20002)) {
      clearToken()
      ElMessage.error(body.msg || '登录已失效，请重新登录')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
      return Promise.reject(new ApiBusinessError(body.code, body.msg))
    }

    if (body) {
      ElMessage.error(body.msg || `请求失败（HTTP ${status}）`)
      return Promise.reject(new ApiBusinessError(body.code, body.msg))
    }

    ElMessage.error(error.message || '网络异常，请稍后重试')
    return Promise.reject(error)
  },
)

/** 业务错误（携带后端 code），页面 catch 后可按 code 分支处理 */
export class ApiBusinessError extends Error {
  code: number
  constructor(code: number, msg: string) {
    super(msg)
    this.code = code
  }
}

export async function get<T>(url: string, params?: object): Promise<ApiResult<T>> {
  const resp = await instance.get(url, { params })
  return resp.data as ApiResult<T>
}

export async function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<ApiResult<T>> {
  const resp = await instance.post(url, data, config)
  return resp.data as ApiResult<T>
}

export async function put<T>(url: string, data?: unknown): Promise<ApiResult<T>> {
  const resp = await instance.put(url, data)
  return resp.data as ApiResult<T>
}

export async function del<T>(url: string): Promise<ApiResult<T>> {
  const resp = await instance.delete(url)
  return resp.data as ApiResult<T>
}

/** 文件下载（导出 Excel）：blob + 浏览器保存 */
export async function download(url: string, params?: object, filename = 'export.xlsx') {
  const resp = await instance.get(url, { params, responseType: 'blob' })
  const blob = new Blob([resp.data as BlobPart], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  link.click()
  URL.revokeObjectURL(link.href)
}

export default instance
