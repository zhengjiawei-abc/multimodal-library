import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器：自动附加 JWT Token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：401 时清理登录态
api.interceptors.response.use(
  (resp) => resp,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
    return Promise.reject(error)
  }
)

/* ============ 认证 ============ */
export const login = (username, password) =>
  api.post('/auth/login', { username, password })

export const register = (username, password, role = 'reader') =>
  api.post('/auth/register', { username, password, role })

export const forgotPassword = (username, newPassword) =>
  api.post('/auth/forgot-password', { username, newPassword })

export const getCurrentUser = () => api.get('/auth/me')

export const getAllUsers = () => api.get('/auth/users')

/* ============ 图书 ============ */
export const getBooks = () => api.get('/books')
export const getBookById = (id) => api.get(`/books/${id}`)
export const getTopBooks = () => api.get('/books/top10')
export const createBook = (book) => api.post('/books', book)
export const updateBook = (id, book) => api.put(`/books/${id}`, book)
export const deleteBook = (id) => api.delete(`/books/${id}`)

// 上传图书封面，返回 { url }
export const uploadCover = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return api.post('/upload/cover', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/* ============ 检索 ============ */
export const searchBooks = (query, limit = 8) =>
  api.get('/search', { params: { q: query, limit } })

/* ============ RAG 检索增强问答 ============ */
export const ragAsk = (question, limit = 5) =>
  api.post('/rag', { question, limit })

/* ============ 借阅 ============ */
export const borrowBook = (userId, bookId) =>
  api.post('/borrow', { userId, bookId })

export const returnBook = (userId, bookId) =>
  api.post('/borrow/return', { userId, bookId })

export const getUserBorrowRecords = (userId) =>
  api.get(`/borrow/user/${userId}`)

export const getBookBorrowRecords = (bookId) =>
  api.get(`/borrow/book/${bookId}`)

// 全馆借阅流水（管理端）。status: 'active' | 'returned' | undefined
export const getAllBorrowRecords = (status) =>
  api.get('/borrow/all', { params: status ? { status } : {} })

/* ============ 视觉识别 ============ */
export const coverReturn = (userId, imageFile) => {
  const formData = new FormData()
  formData.append('user_id', userId)
  formData.append('image', imageFile)
  return api.post('/vision/cover-return', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/* ============ RAG 流式问答 ============ */
// 两步：① Java 秒回检索+图谱上下文 ② Python 直连 SSE 逐字吐答案
// 回调：onContext({sources, graph, contextBooks})、onThinking(推理片段)、onDelta(答案片段)、onDone({mock, usedContext})
export async function ragStream(question, { onContext, onThinking, onDelta, onDone, onError, signal, limit = 5 } = {}) {
  // ① 检索 + 知识图谱扩展（不含生成，通常毫秒级）
  let ctx
  try {
    const { data } = await api.post('/rag/context', { question, limit })
    ctx = data
    onContext && onContext(data)
  } catch (e) {
    onError && onError(e)
    return
  }

  // ② 直连 AI 微服务的 SSE 流式端点
  try {
    const resp = await fetch('/ai/api/ai/rag/stream', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ question, context_books: ctx.contextBooks || [] }),
      signal
    })
    if (!resp.ok || !resp.body) throw new Error('stream_http_' + resp.status)

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let done = false
    while (!done) {
      const { value, done: rdDone } = await reader.read()
      if (rdDone) break
      buffer += decoder.decode(value, { stream: true })
      // SSE 以空行分隔消息
      let idx
      while ((idx = buffer.indexOf('\n\n')) >= 0) {
        const raw = buffer.slice(0, idx).trim()
        buffer = buffer.slice(idx + 2)
        if (!raw.startsWith('data:')) continue
        const payload = raw.slice(5).trim()
        let msg
        try { msg = JSON.parse(payload) } catch { continue }
        if (msg.event === 'thinking') onThinking && onThinking(msg.text || '')
        else if (msg.event === 'delta') onDelta && onDelta(msg.text || '')
        else if (msg.event === 'done') { done = true; onDone && onDone({ mock: msg.mock, usedContext: msg.used_context }) }
        else if (msg.event === 'error') { done = true; onError && onError(new Error(msg.message || 'stream_error')) }
      }
    }
  } catch (e) {
    onError && onError(e)
  }
}

/* ============ 多模态 Agent ============ */
// message: 用户文本；imageBase64: 可选封面图（data URL 或纯 base64）
export const agentChat = (message, { imageBase64 = null, userId = null } = {}) =>
  api.post('/agent/chat', { message, imageBase64, userId })

/* ============ 知识图谱 ============ */
export const getKnowledgeGraph = () => api.get('/graph')
export const getBookSubgraph = (bookId) => api.get(`/graph/book/${bookId}`)
export const getRelatedBooks = (bookId, limit = 6) =>
  api.get(`/graph/book/${bookId}/related`, { params: { limit } })
export const rebuildGraph = () => api.post('/graph/rebuild')

export default api
