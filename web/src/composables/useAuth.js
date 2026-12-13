import { reactive } from 'vue'
import { authApi } from '../api'
import { getToken, setToken, USER_KEY } from '../api/request'

/**
 * 轻量登录态：单例响应式对象，避免为一个演示项目引入额外的状态管理依赖。
 * token 持久化在 localStorage，刷新页面自动恢复并通过 /api/auth/me 校验有效性。
 */
const state = reactive({
  user: JSON.parse(localStorage.getItem(USER_KEY) || 'null'),
  ready: false
})

function persistUser(user) {
  state.user = user
  if (user) localStorage.setItem(USER_KEY, JSON.stringify(user))
  else localStorage.removeItem(USER_KEY)
}

export function useAuth() {
  const isLoggedIn = () => !!getToken()

  async function login(payload) {
    const data = await authApi.login(payload)
    setToken(data.token)
    persistUser(data.user)
    return data.user
  }

  async function register(payload) {
    const data = await authApi.register(payload)
    setToken(data.token)
    persistUser(data.user)
    return data.user
  }

  /** 启动时调用：有 token 则拉取最新用户信息，失败自动清理。 */
  async function restore() {
    if (!getToken()) {
      state.ready = true
      return null
    }
    try {
      const user = await authApi.me()
      persistUser(user)
    } catch (e) {
      logout()
    } finally {
      state.ready = true
    }
    return state.user
  }

  function logout() {
    setToken('')
    persistUser(null)
  }

  return { state, isLoggedIn, login, register, restore, logout, persistUser }
}