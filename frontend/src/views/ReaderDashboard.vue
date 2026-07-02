<template>
  <div class="dashboard-page">
    <div class="page-head">
      <h1 class="neon-title page-title">读者工作台</h1>
      <div class="mono-label">READER_COMMAND_CENTER :: UID_{{ userId }}</div>
      <div class="title-underline"></div>
    </div>

    <div class="metric-grid">
      <div class="metric-card">
        <span class="metric-num cyan">{{ stats.active }}</span>
        <span class="metric-label">当前在读</span>
      </div>
      <div class="metric-card">
        <span class="metric-num green">{{ stats.returned }}</span>
        <span class="metric-label">已归还</span>
      </div>
      <div class="metric-card">
        <span class="metric-num purple">{{ reservations.length }}</span>
        <span class="metric-label">预约排队</span>
      </div>
      <div class="metric-card">
        <span class="metric-num">{{ monthProgress }}%</span>
        <span class="metric-label">月目标进度</span>
      </div>
    </div>

    <div class="content-grid">
      <section class="panel wide">
        <div class="section-head">
          <div>
            <div class="section-title">智能推荐</div>
            <div class="section-sub">根据借阅历史、收藏和热门馆藏生成</div>
          </div>
          <button class="ghost-btn" @click="$router.push('/search')">去检索</button>
        </div>
        <div v-loading="loading" class="recommend-grid">
          <div v-for="book in recommendations" :key="book.id" class="recommend-card" @click="goDetail(book)">
            <BookCover :book="book" height="148px" class="rec-cover" />
            <div class="rec-title">{{ book.title }}</div>
            <div class="rec-meta">{{ book.author || '佚名' }}</div>
            <div class="rec-reason">{{ reasonOf(book) }}</div>
          </div>
          <div v-if="!loading && recommendations.length === 0" class="empty-mini">暂无推荐，先借阅几本书建立画像</div>
        </div>
      </section>

      <section class="panel">
        <div class="section-title">待办提醒</div>
        <div class="todo-list">
          <div v-for="item in todos" :key="item.text" class="todo-row" :class="item.type">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.text }}</span>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="section-title">快捷入口</div>
        <div class="quick-grid">
          <button @click="$router.push('/my-borrows')"><el-icon><Tickets /></el-icon><span>借阅流水</span></button>
          <button @click="$router.push('/reservations')"><el-icon><Bell /></el-icon><span>我的预约</span></button>
          <button @click="$router.push('/reading-plan')"><el-icon><Aim /></el-icon><span>阅读计划</span></button>
          <button @click="$router.push('/vision')"><el-icon><Camera /></el-icon><span>拍照归还</span></button>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Aim, Bell, Camera, Tickets, Warning, CircleCheck, Star } from '@element-plus/icons-vue'
import { getBooks, getUserBorrowRecords } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'
import BookCover from '@/components/BookCover.vue'
import { loadList, loadPlan } from '@/utils/readerFeatures'

const router = useRouter()
const loading = ref(false)
const books = ref([])
const records = ref([])
const reservations = ref([])
const plan = ref({})

const userId = computed(() => auth.state.userId || 1)
const stats = computed(() => ({
  total: records.value.length,
  active: records.value.filter(r => !r.returnedAt).length,
  returned: records.value.filter(r => r.returnedAt).length,
  thisMonth: records.value.filter(r => {
    const d = new Date(r.borrowedAt)
    const now = new Date()
    return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()
  }).length
}))
const monthProgress = computed(() => {
  const target = Number(plan.value.monthlyTarget || 4)
  return Math.min(100, Math.round((stats.value.thisMonth / Math.max(1, target)) * 100))
})

const borrowedBookIds = computed(() => new Set(records.value.map(r => r.bookId)))
const preferredCategories = computed(() => {
  const counts = {}
  for (const rec of records.value) {
    const book = books.value.find(b => b.id === rec.bookId)
    if (book?.category) counts[book.category] = (counts[book.category] || 0) + 1
  }
  return Object.entries(counts).sort((a, b) => b[1] - a[1]).map(([name]) => name)
})
const recommendations = computed(() => {
  const preferred = preferredCategories.value
  return books.value
    .filter(b => !borrowedBookIds.value.has(b.id))
    .map(b => ({
      ...b,
      _score: (preferred.some(c => (b.category || '').includes(c)) ? 30 : 0) +
        Number(b.borrowCount || 0) +
        ((b.availableCopies ?? 0) > 0 ? 5 : 0)
    }))
    .sort((a, b) => b._score - a._score)
    .slice(0, 6)
})
const todos = computed(() => {
  const list = []
  if (stats.value.active > 0) list.push({ text: `有 ${stats.value.active} 本书正在借阅中`, icon: Warning, type: 'warn' })
  if (reservations.value.length > 0) list.push({ text: `${reservations.value.length} 条预约等待处理`, icon: Bell, type: 'info' })
  if (monthProgress.value >= 100) list.push({ text: '本月阅读目标已达成', icon: CircleCheck, type: 'ok' })
  else list.push({ text: `本月目标还差 ${Math.max(0, (plan.value.monthlyTarget || 4) - stats.value.thisMonth)} 本`, icon: Aim, type: 'info' })
  list.push({ text: '可以在书架里记录阅读进度和笔记', icon: Star, type: 'ok' })
  return list
})

const goDetail = (book) => router.push(`/book/${book.id}`)
const reasonOf = (book) => preferredCategories.value.some(c => (book.category || '').includes(c))
  ? `匹配偏好：${book.category || '未分类'}`
  : `热度 ${book.borrowCount || 0} · 可借 ${book.availableCopies ?? 0}`

const load = async () => {
  loading.value = true
  reservations.value = loadList('reservations', userId.value).filter(item => item.status === 'waiting')
  plan.value = loadPlan(userId.value)
  try {
    const [bookRes, recRes] = await Promise.all([
      getBooks(),
      getUserBorrowRecords(userId.value)
    ])
    books.value = bookRes.data || []
    records.value = recRes.data || []
  } catch (e) {
    ElMessage.error('加载读者工作台失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.dashboard-page { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline { height: 2px; width: 100%; margin-top: 16px; background: linear-gradient(90deg, var(--neon-cyan), transparent); }
.metric-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 24px; }
.metric-card, .panel { background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 12px; }
.metric-card { padding: 18px 20px; display: flex; flex-direction: column; gap: 6px; }
.metric-num { font-size: 30px; font-weight: 800; color: var(--text-primary); }
.metric-num.cyan { color: var(--neon-cyan); text-shadow: var(--glow-cyan); }
.metric-num.green { color: var(--neon-green); }
.metric-num.purple { color: var(--neon-purple); }
.metric-label, .section-sub { font-size: 13px; color: var(--text-secondary); }
.content-grid { display: grid; grid-template-columns: 1.4fr 1fr; gap: 20px; align-items: start; }
.panel { padding: 22px; }
.panel.wide { grid-row: span 2; }
.section-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18px; }
.section-title { font-size: 15px; font-weight: 700; color: var(--neon-cyan); padding-left: 10px; border-left: 3px solid var(--neon-cyan); margin-bottom: 8px; }
.ghost-btn { padding: 8px 16px; border-radius: 8px; border: 1px solid var(--border-line); background: var(--bg-elevated); color: var(--text-primary); cursor: pointer; }
.ghost-btn:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }
.recommend-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; min-height: 180px; }
.recommend-card { background: var(--bg-elevated); border: 1px solid var(--border-line); border-radius: 10px; padding: 12px; cursor: pointer; transition: all 0.2s; }
.recommend-card:hover { border-color: var(--border-glow); box-shadow: var(--glow-cyan); transform: translateY(-3px); }
.rec-cover { border-radius: 8px; margin-bottom: 10px; }
.rec-title { color: var(--text-primary); font-weight: 700; font-size: 14px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.rec-meta, .rec-reason { color: var(--text-secondary); font-size: 12px; margin-top: 5px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.rec-reason { color: var(--neon-green); }
.todo-list { display: flex; flex-direction: column; gap: 10px; margin-top: 16px; }
.todo-row { display: flex; align-items: center; gap: 10px; padding: 11px 12px; border-radius: 9px; background: var(--bg-elevated); color: var(--text-secondary); }
.todo-row.warn { color: #ffb347; }
.todo-row.ok { color: var(--neon-green); }
.todo-row.info { color: var(--neon-cyan); }
.quick-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-top: 16px; }
.quick-grid button { display: flex; align-items: center; justify-content: center; gap: 8px; min-height: 52px; border: 1px solid var(--border-line); border-radius: 10px; background: var(--bg-elevated); color: var(--text-primary); cursor: pointer; }
.quick-grid button:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }
.empty-mini { grid-column: 1 / -1; color: var(--text-muted); text-align: center; padding: 50px 0; }
@media (max-width: 1000px) {
  .metric-grid, .content-grid { grid-template-columns: repeat(2, 1fr); }
  .panel.wide { grid-column: 1 / -1; }
  .recommend-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 700px) {
  .metric-grid, .content-grid, .recommend-grid { grid-template-columns: 1fr; }
}
</style>
