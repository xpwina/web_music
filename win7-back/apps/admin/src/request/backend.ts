/**
 * 后台接口地址：读取 public/backend-url.txt，接口请求统一拼接该地址。
 */
const BACKEND_URL_FILE = `${import.meta.env.BASE_URL}backend-url.txt`
const DEFAULT_BASE_URL = import.meta.env.VITE_API_BASE_PATH || ''

let loadPromise: Promise<string> | null = null
let resolvedBaseUrl = ''

const normalize = (value: string): string => {
  const url = value.replace(/^\uFEFF/, '').trim()
  if (!url || url.startsWith('#')) {
    return DEFAULT_BASE_URL
  }
  return url.replace(/\/+$/, '')
}

export const loadBackendBaseUrl = (): Promise<string> => {
  if (!loadPromise) {
    loadPromise = fetch(BACKEND_URL_FILE, { cache: 'no-store' })
      .then((response) => (response.ok ? response.text() : ''))
      .then(normalize)
      .catch(() => DEFAULT_BASE_URL)
      .then((url) => {
        resolvedBaseUrl = url
        return url
      })
  }
  return loadPromise
}

/**
 * 将后端返回的 /files/... 等相对地址拼接为后台服务地址。
 */
export const resolveAssetUrl = (url?: string | null): string => {
  if (!url) return ''
  if (/^(?:https?:)?\/\//i.test(url) || url.startsWith('data:') || url.startsWith('blob:')) {
    return url
  }
  if (!resolvedBaseUrl) {
    return url
  }
  return `${resolvedBaseUrl}${url.startsWith('/') ? '' : '/'}${url}`
}
