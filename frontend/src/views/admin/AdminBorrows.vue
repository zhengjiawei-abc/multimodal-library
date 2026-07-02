<template>
  <div class="admin-borrows">
    <div class="page-head">
      <h1 class="neon-title page-title">借阅流水</h1>
      <div class="mono-label">BORROW_LEDGER :: LIBRARY_WIDE</div>
      <div class="title-underline"></div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">流水总数</div>
        <div class="stat-value">{{ records.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">借阅中</div>
        <div class="stat-value heat">{{ activeCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">已归还</div>
        <div class="stat-value cyan">{{ returnedCount }}</div>
      </div>
    </div>

    <div class="toolbar">
      <div class="filter-tabs">
        <button :class="{ active: filter === 'all' }" @click="setFilter('all')">全部</button>
        <button :class="{ active: filter === 'active' }" @click="setFilter('active')">借阅中</button>
        <button :class="{ active: filter === 'returned' }" @click="setFilter('returned')">已归还</button>
        <button :class="{ active: filter === 'overdue' }" @click="setFilter('overdue')">疑似逾期</button>
      </div>
      <button class="ghost-btn" @click="exportRecords">
        <el-icon><Download /></el-icon> 导出
      </button>
      <button class="ghost-btn" @click="load">
        <el-icon><Refresh /></el-icon> 刷新
      </button>
    </div>

    <div v-loading="loading" class="table-wrap">
      <table class="admin-table">
        <thead>
          <tr>
            <th>记录 ID</th><th>用户 ID</th><th>图书</th>
            <th>借出时间</th><th>归还时间</th><th>状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in shownRecords" :key="r.id">
            <td>{{ r.id }}</td>
            <td>{{ r.userId }}</td>
            <td class="title-cell">{{ titleOf(r) }}</td>
            <td>{{ fmt(r.borrowedAt) }}</td>
            <td>{{ fmt(r.returnedAt) || '—' }}</td>
            <td>
              <span class="badge" :class="statusClass(r)">
                {{ statusText(r) }}
              </span>
            </td>
          </tr>
          <tr v-if="!loading && shownRecords.length === 0">
            <td colspan="6" class="empty-cell">暂无借阅流水</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh, Download } from '@element-plus/icons-vue'
import { getAllBorrowRecords, getBooks } from '@/api'
import { ElMessage } from 'element-plus'

const records = ref([])
const bookMap = ref({})
const loading = ref(false)
const filter = ref('all')

const activeCount = computed(() => records.value.filter(r => !r.returnedAt).length)
const returnedCount = computed(() => records.value.filter(r => r.returnedAt).length)
const shownRecords = computed(() => {
  if (filter.value === 'overdue') return records.value.filter(r => !r.returnedAt && borrowedDays(r) > 30)
  return records.value
})

const titleOf = (r) => bookMap.value[r.bookId]?.title || `图书 #${r.bookId}`
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')
const borrowedDays = (r) => {
  const start = new Date(r.borrowedAt)
  if (Number.isNaN(start.getTime())) return 0
  return Math.max(0, Math.floor((Date.now() - start.getTime()) / 86400000))
}
const statusText = (r) => r.returnedAt ? '已归还' : (borrowedDays(r) > 30 ? `逾期 ${borrowedDays(r)} 天` : '借阅中')
const statusClass = (r) => r.returnedAt ? 'returned' : (borrowedDays(r) > 30 ? 'overdue' : 'active')

const load = async () => {
  loading.value = true
  try {
    const status = ['all', 'overdue'].includes(filter.value) ? undefined : filter.value
    const [recRes, bookRes] = await Promise.all([
      getAllBorrowRecords(status),
      getBooks()
    ])
    records.value = (recRes.data || []).sort((a, b) =>
      String(b.borrowedAt).localeCompare(String(a.borrowedAt))
    )
    const map = {}
    for (const b of bookRes.data || []) map[b.id] = b
    bookMap.value = map
  } catch (e) {
    ElMessage.error('加载借阅流水失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const setFilter = (f) => {
  filter.value = f
  load()
}

const exportRecords = () => {
  const rows = [
    ['记录ID', '用户ID', '图书ID', '图书', '借出时间', '归还时间', '状态'],
    ...shownRecords.value.map(r => [r.id, r.userId, r.bookId, titleOf(r), fmt(r.borrowedAt), fmt(r.returnedAt) || '', statusText(r)])
  ]
  downloadCsv('borrow_records_export.csv', rows)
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

onMounted(load)
</script>

<style scoped>
.admin-borrows { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 36px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-purple), transparent);
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}
.stat-card {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  padding: 22px;
}
.stat-label { font-size: 13px; color: var(--text-muted); margin-bottom: 10px; }
.stat-value { font-size: 34px; font-weight: 800; color: var(--text-primary); }
.stat-value.cyan { color: var(--neon-cyan); }
.stat-value.heat { color: var(--neon-pink); }

.toolbar { display: flex; gap: 12px; margin-bottom: 20px; align-items: center; }
.filter-tabs { display: flex; gap: 10px; }
.filter-tabs button {
  padding: 9px 20px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 9px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
}
.filter-tabs button.active {
  border-color: var(--neon-purple);
  color: var(--neon-purple);
  box-shadow: 0 0 12px rgba(177,74,237,0.4);
}
.ghost-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border: 1px solid var(--border-line); border-radius: 8px;
  background: var(--bg-card); color: var(--text-secondary); cursor: pointer; transition: all 0.2s;
}
.ghost-btn:hover { border-color: var(--neon-purple); color: var(--neon-purple); }

.table-wrap {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  overflow: hidden;
}
.admin-table { width: 100%; border-collapse: collapse; }
.admin-table th, .admin-table td {
  text-align: left; padding: 14px 18px;
  border-bottom: 1px solid var(--border-line); font-size: 14px;
}
.admin-table th { color: var(--text-muted); font-weight: 600; background: var(--bg-elevated); }
.admin-table td { color: var(--text-secondary); }
.title-cell { color: var(--text-primary); font-weight: 600; }
.badge { font-size: 12px; padding: 4px 10px; border-radius: 6px; }
.badge.active { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.badge.returned { color: var(--text-muted); background: rgba(90,107,133,0.12); }
.badge.overdue { color: #ffb347; background: rgba(255,179,71,0.12); }
.empty-cell { text-align: center; color: var(--text-muted); padding: 40px; }
</style>
