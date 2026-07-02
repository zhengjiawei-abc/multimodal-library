<template>
  <div class="admin-reports">
    <div class="page-head">
      <h1 class="neon-title page-title">运营分析</h1>
      <div class="mono-label">OPS_ANALYTICS :: INVENTORY_AND_RISK</div>
      <div class="title-underline"></div>
    </div>

    <div v-loading="loading" class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">库存利用率</div>
        <div class="stat-value cyan">{{ inventoryUsage }}%</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">低库存图书</div>
        <div class="stat-value heat">{{ lowStockBooks.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">疑似逾期</div>
        <div class="stat-value warn">{{ overdueRecords.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">活跃读者</div>
        <div class="stat-value">{{ activeReaderCount }}</div>
      </div>
    </div>

    <div class="panel-grid">
      <section class="panel">
        <div class="panel-title">库存预警</div>
        <div v-for="book in lowStockBooks" :key="book.id" class="risk-row">
          <div>
            <div class="risk-title">{{ book.title }}</div>
            <div class="risk-sub">{{ book.category || '未分类' }} · 热度 {{ book.borrowCount || 0 }}</div>
          </div>
          <span class="risk-badge">{{ book.availableCopies ?? 0 }}/{{ book.totalCopies ?? 0 }}</span>
        </div>
        <div v-if="lowStockBooks.length === 0" class="empty-mini">库存状态稳定</div>
      </section>

      <section class="panel">
        <div class="panel-title">逾期风险</div>
        <div v-for="rec in overdueRecords" :key="rec.id" class="risk-row">
          <div>
            <div class="risk-title">{{ titleOf(rec) }}</div>
            <div class="risk-sub">用户 #{{ rec.userId }} · 已借 {{ borrowedDays(rec) }} 天</div>
          </div>
          <span class="risk-badge danger">{{ fmt(rec.borrowedAt) }}</span>
        </div>
        <div v-if="overdueRecords.length === 0" class="empty-mini">暂无逾期风险</div>
      </section>

      <section class="panel wide">
        <div class="panel-head">
          <div class="panel-title">分类借阅热度</div>
          <button class="ghost-btn" @click="exportReport">导出运营报表</button>
        </div>
        <div class="category-bars">
          <div v-for="item in categoryStats" :key="item.name" class="bar-row">
            <span class="bar-label">{{ item.name }}</span>
            <div class="bar-track"><div class="bar-fill" :style="{ width: item.percent + '%' }"></div></div>
            <span class="bar-value">{{ item.count }}</span>
          </div>
          <div v-if="categoryStats.length === 0" class="empty-mini">暂无分类数据</div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getBooks, getAllUsers, getAllBorrowRecords } from '@/api'
import { ElMessage } from 'element-plus'

const books = ref([])
const users = ref([])
const records = ref([])
const loading = ref(false)

const activeRecords = computed(() => records.value.filter(r => !r.returnedAt))
const lowStockBooks = computed(() => books.value
  .filter(b => (b.totalCopies ?? 0) > 0 && (b.availableCopies ?? 0) <= Math.max(1, Math.floor((b.totalCopies ?? 0) * 0.2)))
  .sort((a, b) => (a.availableCopies ?? 0) - (b.availableCopies ?? 0))
  .slice(0, 8))
const overdueRecords = computed(() => activeRecords.value
  .filter(r => borrowedDays(r) > 30)
  .sort((a, b) => borrowedDays(b) - borrowedDays(a))
  .slice(0, 8))
const inventoryUsage = computed(() => {
  const total = books.value.reduce((sum, b) => sum + (b.totalCopies ?? 0), 0)
  const available = books.value.reduce((sum, b) => sum + (b.availableCopies ?? 0), 0)
  if (!total) return 0
  return Math.round(((total - available) / total) * 100)
})
const activeReaderCount = computed(() => new Set(activeRecords.value.map(r => r.userId)).size)
const bookMap = computed(() => Object.fromEntries(books.value.map(b => [b.id, b])))
const categoryStats = computed(() => {
  const map = {}
  for (const b of books.value) {
    const name = b.category || '未分类'
    map[name] = (map[name] || 0) + (b.borrowCount ?? 0)
  }
  const max = Math.max(1, ...Object.values(map))
  return Object.entries(map)
    .map(([name, count]) => ({ name, count, percent: Math.round((count / max) * 100) }))
    .sort((a, b) => b.count - a.count)
})

const borrowedDays = (rec) => {
  const start = new Date(rec.borrowedAt)
  if (Number.isNaN(start.getTime())) return 0
  return Math.max(0, Math.floor((Date.now() - start.getTime()) / 86400000))
}
const titleOf = (rec) => bookMap.value[rec.bookId]?.title || `图书 #${rec.bookId}`
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 10) : '-')

const exportReport = () => {
  const rows = [
    ['指标', '数值'],
    ['馆藏品种', books.value.length],
    ['注册用户', users.value.length],
    ['当前在借', activeRecords.value.length],
    ['低库存图书', lowStockBooks.value.length],
    ['疑似逾期', overdueRecords.value.length],
    ['库存利用率', `${inventoryUsage.value}%`]
  ]
  downloadCsv('library_ops_report.csv', rows)
}

const downloadCsv = (filename, rows) => {
  const csv = rows.map(row => row.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n')
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

const load = async () => {
  loading.value = true
  try {
    const [bookRes, userRes, recordRes] = await Promise.all([
      getBooks(),
      getAllUsers().catch(() => ({ data: [] })),
      getAllBorrowRecords().catch(() => ({ data: [] }))
    ])
    books.value = bookRes.data || []
    users.value = userRes.data || []
    records.value = recordRes.data || []
  } catch (e) {
    ElMessage.error('加载运营分析失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.admin-reports { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 36px; font-weight: 800; margin-bottom: 8px; }
.title-underline { height: 2px; width: 100%; margin-top: 16px; background: linear-gradient(90deg, var(--neon-purple), transparent); }
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 18px; margin-bottom: 22px; }
.stat-card, .panel { background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 12px; }
.stat-card { padding: 20px; }
.stat-label { color: var(--text-muted); font-size: 13px; margin-bottom: 10px; }
.stat-value { color: var(--text-primary); font-size: 32px; font-weight: 800; }
.stat-value.cyan { color: var(--neon-cyan); }
.stat-value.heat { color: var(--neon-pink); }
.stat-value.warn { color: #ffb347; }
.panel-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }
.panel { padding: 22px; }
.panel.wide { grid-column: 1 / -1; }
.panel-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.panel-title { font-size: 15px; font-weight: 700; color: var(--neon-purple); margin-bottom: 16px; padding-left: 10px; border-left: 3px solid var(--neon-purple); }
.risk-row { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 12px 0; border-bottom: 1px solid var(--border-line); }
.risk-title { color: var(--text-primary); font-weight: 700; font-size: 14px; }
.risk-sub { color: var(--text-secondary); font-size: 12px; margin-top: 5px; }
.risk-badge { color: var(--neon-cyan); background: rgba(45,226,230,0.12); border-radius: 7px; padding: 5px 10px; white-space: nowrap; font-size: 12px; }
.risk-badge.danger { color: #ffb347; background: rgba(255,179,71,0.12); }
.category-bars { display: flex; flex-direction: column; gap: 12px; }
.bar-row { display: grid; grid-template-columns: 140px 1fr 50px; align-items: center; gap: 14px; }
.bar-label { color: var(--text-secondary); font-size: 13px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.bar-track { height: 10px; background: var(--bg-elevated); border-radius: 999px; overflow: hidden; }
.bar-fill { height: 100%; background: linear-gradient(90deg, var(--neon-purple), var(--neon-cyan)); border-radius: 999px; }
.bar-value { color: var(--neon-cyan); font-weight: 700; }
.ghost-btn { padding: 9px 16px; border: 1px solid var(--border-line); border-radius: 8px; background: var(--bg-elevated); color: var(--text-secondary); cursor: pointer; }
.ghost-btn:hover { border-color: var(--neon-purple); color: var(--neon-purple); }
.empty-mini { color: var(--text-muted); font-size: 14px; padding: 12px 0; }
@media (max-width: 900px) {
  .stat-grid, .panel-grid { grid-template-columns: 1fr 1fr; }
}
</style>
