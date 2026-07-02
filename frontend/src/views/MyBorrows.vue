<template>
  <div class="borrows-page">
    <div class="page-head">
      <h1 class="neon-title page-title">我的借阅</h1>
      <div class="mono-label">USER_BORROW_LEDGER :: UID_{{ userId }}</div>
      <div class="title-underline"></div>
    </div>

    <div class="stat-row">
      <div class="stat-box">
        <span class="stat-num">{{ activeRecords.length }}</span>
        <span class="stat-label">借阅中</span>
      </div>
      <div class="stat-box">
        <span class="stat-num">{{ returnedRecords.length }}</span>
        <span class="stat-label">已归还</span>
      </div>
      <div class="stat-box">
        <span class="stat-num">{{ records.length }}</span>
        <span class="stat-label">历史总计</span>
      </div>
    </div>

    <div class="filter-tabs">
      <button :class="{ active: filter === 'active' }" @click="filter = 'active'">借阅中</button>
      <button :class="{ active: filter === 'all' }" @click="filter = 'all'">全部记录</button>
    </div>

    <div v-loading="loading" class="record-list">
      <div
        v-for="(rec, idx) in shownRecords"
        :key="rec.id"
        class="record-row fade-in-up"
        :style="{ animationDelay: (idx * 0.04) + 's' }"
      >
        <div class="rec-cover" :style="coverStyle(rec)"></div>
        <div class="rec-body">
          <div class="rec-title">{{ titleOf(rec) }}</div>
          <div class="rec-meta mono-label">
            借出 {{ fmt(rec.borrowedAt) }}
            <span v-if="rec.returnedAt"> · 归还 {{ fmt(rec.returnedAt) }}</span>
          </div>
        </div>
        <div class="rec-action">
          <span v-if="rec.returnedAt" class="badge returned">已归还</span>
          <template v-else>
            <span class="badge active">借阅中</span>
            <button class="return-btn" :disabled="returning === rec.bookId" @click="doReturn(rec)">
              {{ returning === rec.bookId ? '处理中...' : '归还' }}
            </button>
          </template>
        </div>
      </div>

      <div v-if="!loading && shownRecords.length === 0" class="empty-state">
        <el-icon :size="48"><Notebook /></el-icon>
        <p>{{ filter === 'active' ? '当前没有借阅中的图书' : '暂无借阅记录' }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Notebook } from '@element-plus/icons-vue'
import { getUserBorrowRecords, returnBook, getBooks } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'

const records = ref([])
const bookMap = ref({})
const loading = ref(false)
const returning = ref(null)
const filter = ref('active')

const userId = computed(() => auth.state.userId || 1)

const gradients = [
  'linear-gradient(135deg, #1a2a6c, #2de2e6)',
  'linear-gradient(135deg, #41295a, #b14aed)',
  'linear-gradient(135deg, #0f2027, #3a86ff)',
  'linear-gradient(135deg, #16222a, #2ee6a0)',
  'linear-gradient(135deg, #42275a, #ff4d6d)'
]

const activeRecords = computed(() => records.value.filter(r => !r.returnedAt))
const returnedRecords = computed(() => records.value.filter(r => r.returnedAt))
const shownRecords = computed(() =>
  filter.value === 'active' ? activeRecords.value : records.value
)

const titleOf = (rec) => bookMap.value[rec.bookId]?.title || `图书 #${rec.bookId}`
const coverStyle = (rec) => {
  const book = bookMap.value[rec.bookId]
  const url = book?.coverUrl
  if (url) return { backgroundImage: `url(${url})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  return { background: gradients[rec.bookId % gradients.length] }
}
const fmt = (t) => {
  if (!t) return '-'
  return String(t).replace('T', ' ').slice(0, 16)
}

const load = async () => {
  loading.value = true
  try {
    const [recRes, bookRes] = await Promise.all([
      getUserBorrowRecords(userId.value),
      getBooks()
    ])
    records.value = (recRes.data || []).sort((a, b) =>
      String(b.borrowedAt).localeCompare(String(a.borrowedAt))
    )
    const map = {}
    for (const b of bookRes.data || []) map[b.id] = b
    bookMap.value = map
  } catch (e) {
    ElMessage.error('加载借阅记录失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const doReturn = async (rec) => {
  returning.value = rec.bookId
  try {
    await returnBook(userId.value, rec.bookId)
    ElMessage.success(`《${titleOf(rec)}》归还成功`)
    await load()
  } catch (e) {
    ElMessage.error('归还失败：' + (e.response?.data?.message || e.message))
  } finally {
    returning.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.borrows-page { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

.stat-row { display: flex; gap: 18px; margin-bottom: 24px; }
.stat-box {
  flex: 1;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.stat-num { font-size: 30px; font-weight: 800; color: var(--neon-cyan); text-shadow: var(--glow-cyan); }
.stat-label { font-size: 13px; color: var(--text-secondary); }

.filter-tabs { display: flex; gap: 10px; margin-bottom: 20px; }
.filter-tabs button {
  padding: 9px 22px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 9px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
}
.filter-tabs button.active {
  border-color: var(--neon-cyan);
  color: var(--neon-cyan);
  box-shadow: var(--glow-cyan);
}

.record-list { display: flex; flex-direction: column; gap: 12px; }
.record-row {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 14px 20px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  transition: all 0.25s;
}
.record-row:hover { border-color: var(--border-glow); box-shadow: var(--glow-cyan); }
.rec-cover { width: 46px; height: 62px; border-radius: 6px; flex-shrink: 0; }
.rec-body { flex: 1; }
.rec-title { font-size: 16px; font-weight: 700; color: var(--text-primary); margin-bottom: 6px; }
.rec-meta { font-size: 12px; }
.rec-action { display: flex; align-items: center; gap: 12px; }
.badge { font-size: 12px; padding: 4px 10px; border-radius: 6px; }
.badge.active { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.badge.returned { color: var(--text-muted); background: rgba(90,107,133,0.12); }
.return-btn {
  padding: 7px 18px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--neon-green), var(--neon-cyan));
  color: #04121f;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
}
.return-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.return-btn:disabled { opacity: 0.4; cursor: not-allowed; }

.empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
.empty-state p { margin-top: 16px; }
</style>
