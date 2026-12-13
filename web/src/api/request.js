/**
 * 统一请求层：收敛 baseURL、鉴权头、错误处理。
 * - 全站使用相对路径（/api/...），天然适配「同源部署」及各平台打包（Electron / uni-app WebView）；
 *   如需指向独立后端域名，只改这里或注入 VITE_API_BASE 即可。
 * - 未授权（401）时清理本地登录态并广播事件，由 App 层跳转登录页。
 */
const API_BASE = import.meta.env.VITE_API_BASE || ''

export const TOKEN_KEY = 'ly_token'
export const USER_KEY = 'ly_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
}

async function request(path, { method = 'GET', body, isForm = false } = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body && !isForm) headers['Content-Type'] = 'application/json'

  let res
  try {
    res = await fetch(API_BASE + path, {
      method,
      headers,
      body: body ? (isForm ? body : JSON.stringify(body)) : undefined
    })
  } catch (e) {
    throw new Error('网络异常，请检查后端服务是否已启动')
  }

  if (res.status === 401) {
    setToken('')
    localStorage.removeItem(USER_KEY)
    window.dispatchEvent(new CustomEvent('ly:unauthorized'))
    throw new Error('登录已过期，请重新登录')
  }

  let json
  try {
    json = await res.json()
  } catch (e) {
    throw new Error(`服务响应异常（HTTP ${res.status}）`)
  }
  if (json.code !== 0) throw new Error(json.msg || '请求失败')
  return json.data
}

export default request