import { reactive, computed } from 'vue'
import { login as apiLogin, register as apiRegister, getCurrentUser } from '@/api'

const STORAGE_KEY = 'lib_auth'

function loadInitial() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) return JSON.parse(raw)
  } catch (e) {
    /* ignore corrupted storage */
  }
  return { token: '', userId: null, username: '', role: '' }
}

const state = reactive(loadInitial())

function persist() {
  localStorage.setItem(
    STORAGE_KEY,
    JSON.stringify({
      token: state.token,
      userId: state.userId,
      username: state.username,
      role: state.role
    })
  )
  // 同步裸 token，供 axios 请求拦截器读取
  if (state.token) {
    localStorage.setItem('token', state.token)
  } else {
    localStorage.removeItem('token')
  }
}

function applyToken(data) {
  state.token = data.accessToken
  state.userId = data.userId
  state.username = data.username
  state.role = data.role
  persist()
}

export const auth = {
  state,
  isLoggedIn: computed(() => !!state.token),
  isAdmin: computed(() => state.role === 'admin'),

  async login(username, password) {
    const { data } = await apiLogin(username, password)
    applyToken(data)
    return data
  },

  async register(username, password, role = 'reader') {
    const { data } = await apiRegister(username, password, role)
    applyToken(data)
    return data
  },

  async refreshProfile() {
    if (!state.token) return null
    const { data } = await getCurrentUser()
    state.userId = data.id
    state.username = data.username
    state.role = data.role
    persist()
    return data
  },

  logout() {
    state.token = ''
    state.userId = null
    state.username = ''
    state.role = ''
    localStorage.removeItem(STORAGE_KEY)
    localStorage.removeItem('token')
  }
}

export default auth
