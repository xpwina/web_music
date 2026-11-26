import { ElMessage } from 'element-plus'
import { createRequest, isCancel, type AxiosResponse, type RequestConfig } from '@vea/request'
import { CONTENT_TYPE, REQUEST_TIMEOUT, SUCCESS_CODE } from '@/constants'
import { useUserStoreWithOut } from '@/store/modules/user'
import { loadBackendBaseUrl } from './backend'

export interface ApiResponse<Data = unknown> {
  code: number
  data: Data
  message?: string
}

const normalizeRequestKey = (url = '') => url.replace(/^\/mock(?=\/)/, '')
const useBrowserMock = import.meta.env.PROD && import.meta.env.VITE_USE_MOCK === 'true'
const SESSION_STORAGE_KEY = 'vea-session-v1'

const readStoredToken = (): string => {
  try {
    if (typeof localStorage === 'undefined') return ''
    const raw = localStorage.getItem(SESSION_STORAGE_KEY)
    if (!raw) return ''
    const session = JSON.parse(raw) as { token?: string }
    return session?.token || ''
  } catch {
    return ''
  }
}

const getHeader = (headers: any, name: string) => {
  if (!headers) return undefined
  if (typeof headers.get === 'function') return headers.get(name)
  return headers[name] ?? headers[name.toLowerCase()]
}

const client = createRequest({
  axiosConfig: {
    baseURL: import.meta.env.VITE_API_BASE_PATH,
    adapter: useBrowserMock ? 'fetch' : undefined,
    timeout: REQUEST_TIMEOUT
  },
  async beforeRequest(config) {
    const backendBaseUrl = await loadBackendBaseUrl()
    const userStore = useUserStoreWithOut()
    const token = userStore.token || readStoredToken()
    const isFormData = typeof FormData !== 'undefined' && config.data instanceof FormData
    return {
      ...config,
      ...(backendBaseUrl ? { baseURL: backendBaseUrl } : {}),
      headers: {
        ...(isFormData ? {} : { 'Content-Type': CONTENT_TYPE }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...config.headers
      }
    }
  },
  transformResponse(response: AxiosResponse) {
    if (response.config.responseType === 'blob') return response

    const result = response.data as ApiResponse
    if (result.code === SUCCESS_CODE) return result

    if (result.code === 401 && getHeader(response.config.headers, 'Authorization')) {
      void useUserStoreWithOut().logout()
    }
    throw Object.assign(new Error(result.message || `Request failed (${result.code})`), {
      code: result.code
    })
  },
  onError(error) {
    if (!isCancel(error)) {
      const errorData = error as {
        config?: { headers?: unknown }
        response?: { status?: number }
      }
      const status = errorData.response?.status
      if (status === 401 && getHeader(errorData.config?.headers, 'Authorization')) {
        void useUserStoreWithOut().logout()
      }
      ElMessage.error(error instanceof Error ? error.message : String(error))
    }
  },
  getRequestKey: (config) => normalizeRequestKey(config.url)
})

client.instance.interceptors.response.use(
  (response) => response,
  async (error) => {
    const config = error?.config as (RequestConfig & { __retried?: boolean }) | undefined
    const status = (error as { response?: { status?: number } } | undefined)?.response?.status
    const url = String(config?.url || '')
    if (status === 401 && config && !config.__retried && !url.includes('/auth/login')) {
      config.__retried = true
      const storedToken = readStoredToken()
      if (storedToken) {
        config.headers = {
          ...(config.headers as Record<string, any>),
          Authorization: `Bearer ${storedToken}`
        }
      }
      await new Promise((resolve) => setTimeout(resolve, 800))
      return client.instance.request(config)
    }
    return Promise.reject(error)
  }
)

export default {
  get: <Data = unknown>(config: RequestConfig) => client.get<ApiResponse<Data>>(config),
  post: <Data = unknown>(config: RequestConfig) => client.post<ApiResponse<Data>>(config),
  delete: <Data = unknown>(config: RequestConfig) => client.delete<ApiResponse<Data>>(config),
  put: <Data = unknown>(config: RequestConfig) => client.put<ApiResponse<Data>>(config),
  cancelRequest: (url: string | string[]) => {
    const keys = (Array.isArray(url) ? url : [url]).map(normalizeRequestKey)
    client.cancelRequest(keys)
  },
  cancelAllRequest: client.cancelAllRequest
}
