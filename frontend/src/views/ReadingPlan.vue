<template>
  <div class="plan-page">
    <div class="page-head">
      <h1 class="neon-title page-title">阅读计划</h1>
      <div class="mono-label">READING_PLAN :: UID_{{ userId }}</div>
      <div class="title-underline"></div>
    </div>

    <div class="plan-grid">
      <section class="panel">
        <div class="section-title">本月目标</div>
        <div class="target-row">
          <button @click="adjustTarget(-1)">-</button>
          <div>
            <div class="target-num">{{ plan.monthlyTarget }}</div>
            <div class="target-label">本 / 月</div>
          </div>
          <button @click="adjustTarget(1)">+</button>
        </div>
        <div class="progress">
          <div class="progress-fill" :style="{ width: progress + '%' }"></div>
        </div>
        <div class="progress-copy">已完成 {{ stats.thisMonth }} 本，进度 {{ progress }}%</div>
        <textarea v-model="plan.reminder" class="reminder" rows="3" @blur="persist" />
      </section>

      <section class="panel wide">
        <div class="section-title">在读进度与笔记</div>
        <div v-loading="loading" class="reading-list">
          <div v-for="book in activeBooks" :key="book.id" class="reading-row">
            <BookCover :book="book" height="96px" class="book-cover" @click="goDetail(book)" />
            <div class="reading-main">
              <div class="reading-title" @click="goDetail(book)">{{ book.title }}</div>
              <div class="reading-meta">{{ book.author || '佚名' }}</div>
              <input
                v-model="notes[book.id].note"
                class="note-input"
                placeholder="记录一句阅读笔记"
                @blur="saveNote(book.id)"
              />
            </div>
            <div class="slider-box">
              <input
                v-model.number="notes[book.id].progress"
                type="range"
                min="0"
                max="100"
                @change="saveNote(book.id)"
              />
              <span>{{ notes[book.id].progress || 0 }}%</span>
            </div>
          </div>
          <div v-if="!loading && activeBooks.length === 0" class="empty-state">
            当前没有在读图书，先去借一本吧
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getBooks, getUserBorrowRecords } from '@/api'
import auth from '@/store/auth'
import BookCover from '@/components/BookCover.vue'
import { loadBookNotes, loadPlan, savePlan, upsertBookNote } from '@/utils/readerFeatures'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const bookMap = ref({})
const notes = ref({})
const plan = ref({ monthlyTarget: 4, reminder: '' })

const userId = computed(() => auth.state.userId || 1)
const stats = computed(() => {
  const now = new Date()
  return {
    thisMonth: records.value.filter(r => {
      const d = new Date(r.borrowedAt)
      return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()
    }).length
  }
})
const progress = computed(() => Math.min(100, Math.round((stats.value.thisMonth / Math.max(1, plan.value.monthlyTarget || 1)) * 100)))
const activeBooks = computed(() => records.value
  .filter(r => !r.returnedAt)
  .map(r => bookMap.value[r.bookId])
  .filter(Boolean))

const goDetail = (book) => router.push(`/book/${book.id}`)
const ensureNote = (bookId) => {
  if (!notes.value[bookId]) notes.value[bookId] = { progress: 0, note: '' }
}
const persist = () => {
  savePlan(userId.value, plan.value)
  ElMessage.success('阅读计划已保存')
}
const adjustTarget = (delta) => {
  plan.value.monthlyTarget = Math.max(1, Math.min(30, Number(plan.value.monthlyTarget || 1) + delta))
  persist()
}
const saveNote = (bookId) => {
  ensureNote(bookId)
  upsertBookNote(userId.value, bookId, notes.value[bookId])
}

const load = async () => {
  loading.value = true
  plan.value = loadPlan(userId.value)
  notes.value = loadBookNotes(userId.value)
  try {
    const [recRes, bookRes] = await Promise.all([
      getUserBorrowRecords(userId.value),
      getBooks()
    ])
    records.value = recRes.data || []
    const map = {}
    for (const b of bookRes.data || []) {
      map[b.id] = b
      ensureNote(b.id)
    }
    bookMap.value = map
  } catch (e) {
    ElMessage.error('加载阅读计划失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.plan-page { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline { height: 2px; width: 100%; margin-top: 16px; background: linear-gradient(90deg, var(--neon-cyan), transparent); }
.plan-grid { display: grid; grid-template-columns: 320px 1fr; gap: 20px; align-items: start; }
.panel { background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 12px; padding: 24px; }
.section-title { font-size: 15px; font-weight: 700; color: var(--neon-cyan); padding-left: 10px; border-left: 3px solid var(--neon-cyan); margin-bottom: 20px; }
.target-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; text-align: center; }
.target-row button { width: 42px; height: 42px; border-radius: 10px; border: 1px solid var(--border-line); background: var(--bg-elevated); color: var(--neon-cyan); font-size: 22px; cursor: pointer; }
.target-num { font-size: 48px; color: var(--neon-cyan); font-weight: 800; text-shadow: var(--glow-cyan); }
.target-label, .progress-copy { color: var(--text-secondary); font-size: 13px; }
.progress { height: 8px; background: var(--bg-elevated); border-radius: 999px; overflow: hidden; margin: 22px 0 10px; }
.progress-fill { height: 100%; background: linear-gradient(90deg, var(--neon-green), var(--neon-cyan)); transition: width 0.3s; }
.reminder { width: 100%; margin-top: 18px; padding: 12px; border-radius: 9px; border: 1px solid var(--border-line); background: var(--bg-elevated); color: var(--text-primary); resize: vertical; outline: none; }
.reading-list { display: flex; flex-direction: column; gap: 12px; min-height: 180px; }
.reading-row { display: flex; align-items: center; gap: 16px; padding: 14px; background: var(--bg-elevated); border: 1px solid var(--border-line); border-radius: 12px; }
.book-cover { width: 68px; flex-shrink: 0; border-radius: 8px; cursor: pointer; }
.reading-main { flex: 1; min-width: 0; }
.reading-title { color: var(--text-primary); font-weight: 700; cursor: pointer; }
.reading-title:hover { color: var(--neon-cyan); }
.reading-meta { color: var(--text-secondary); font-size: 13px; margin: 5px 0 10px; }
.note-input { width: 100%; padding: 9px 11px; border-radius: 8px; border: 1px solid var(--border-line); background: var(--bg-card); color: var(--text-primary); outline: none; }
.slider-box { width: 180px; display: flex; align-items: center; gap: 10px; color: var(--neon-cyan); font-weight: 700; }
.slider-box input { width: 120px; }
.empty-state { color: var(--text-muted); text-align: center; padding: 60px 0; }
@media (max-width: 900px) {
  .plan-grid { grid-template-columns: 1fr; }
  .reading-row { align-items: stretch; flex-direction: column; }
  .slider-box { width: 100%; }
}
</style>
