<template>
  <div class="admin-page">
    <div class="page-head">
      <h1 class="neon-title page-title">运营仪表盘</h1>
      <div class="mono-label">ADMIN_CONSOLE :: OVERVIEW</div>
      <div class="title-underline"></div>
    </div>

    <div v-loading="loading" class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">馆藏品种</div>
        <div class="stat-value">{{ books.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">总副本数</div>
        <div class="stat-value">{{ totalCopies }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">在借中</div>
        <div class="stat-value heat">{{ activeBorrows }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">注册用户</div>
        <div class="stat-value cyan">{{ users.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">累计借阅</div>
        <div class="stat-value cyan">{{ totalBorrowCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">历史归还</div>
        <div class="stat-value">{{ returnedCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">低库存预警</div>
        <div class="stat-value warn">{{ lowStockCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">疑似逾期</div>
        <div class="stat-value warn">{{ overdueCount }}</div>
      </div>
    </div>

    <div class="panel-grid">
      <!-- 热门图书 -->
      <div class="panel">
        <div class="panel-title">热门借阅 Top 5</div>
        <div v-for="(b, i) in topBooks" :key="b.id" class="rank-row">
          <span class="rank-no" :class="{ top: i < 3 }">{{ i + 1 }}</span>
          <span class="rank-title">{{ b.title }}</span>
          <span class="rank-heat">{{ b.borrowCount ?? 0 }}</span>
        </div>
        <div v-if="topBooks.length === 0" class="empty-mini">暂无数据</div>
      </div>

      <!-- 快捷入口 -->
      <div class="panel">
        <div class="panel-title">快捷操作</div>
        <div class="quick-actions">
          <button class="quick-btn" @click="$router.push('/admin/books')">
            <el-icon><Reading /></el-icon> 图书管理
          </button>
          <button class="quick-btn" @click="$router.push('/admin/users')">
            <el-icon><User /></el-icon> 用户管理
          </button>
          <button class="quick-btn" @click="$router.push('/admin/borrows')">
            <el-icon><Tickets /></el-icon> 借阅流水
          </button>
          <button class="quick-btn ghost" @click="loadAll">
            <el-icon><Refresh /></el-icon> 刷新数据
          </button>
          <button class="quick-btn" @click="$router.push('/admin/reports')">
            <el-icon><TrendCharts /></el-icon> 运营分析
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Reading, User, Tickets, Refresh, TrendCharts } from '@element-plus/icons-vue'
import { getBooks, getAllUsers, getAllBorrowRecords } from '@/api'
import { ElMessage } from 'element-plus'

const books = ref([])
const users = ref([])
const records = ref([])
const loading = ref(false)

const totalCopies = computed(() => books.value.reduce((s, b) => s + (b.totalCopies ?? 0), 0))
const totalAvailable = computed(() => books.value.reduce((s, b) => s + (b.availableCopies ?? 0), 0))
const activeBorrows = computed(() => records.value.filter(r => !r.returnedAt).length)
const returnedCount = computed(() => records.value.filter(r => r.returnedAt).length)
const totalBorrowCount = computed(() => books.value.reduce((s, b) => s + (b.borrowCount ?? 0), 0))
const lowStockCount = computed(() => books.value.filter(b => (b.totalCopies ?? 0) > 0 && (b.availableCopies ?? 0) <= Math.max(1, Math.floor((b.totalCopies ?? 0) * 0.2))).length)
const overdueCount = computed(() => records.value.filter(r => !r.returnedAt && borrowedDays(r) > 30).length)
const topBooks = computed(() =>
  [...books.value].sort((a, b) => (b.borrowCount ?? 0) - (a.borrowCount ?? 0)).slice(0, 5)
)
const borrowedDays = (rec) => {
  const start = new Date(rec.borrowedAt)
  if (Number.isNaN(start.getTime())) return 0
  return Math.max(0, Math.floor((Date.now() - start.getTime()) / 86400000))
}

const loadAll = async () => {
  loading.value = true
  try {
    const [bRes, uRes, rRes] = await Promise.all([
      getBooks(),
      getAllUsers().catch(() => ({ data: [] })),
      getAllBorrowRecords().catch(() => ({ data: [] }))
    ])
    books.value = bRes.data || []
    users.value = uRes.data || []
    records.value = rRes.data || []
  } catch (e) {
    ElMessage.error('加载统计数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.admin-page { padding: 28px 36px; }
.page-head { margin-bottom: 28px; }
.page-title { font-size: 38px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-purple), transparent);
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 28px;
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
.stat-value.warn { color: #ffb347; }

.panel-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.panel {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  padding: 22px;
}
.panel-title {
  font-size: 15px; font-weight: 700; color: var(--neon-purple);
  margin-bottom: 18px; padding-left: 10px;
  border-left: 3px solid var(--neon-purple);
}
.rank-row {
  display: flex; align-items: center; gap: 14px;
  padding: 10px 0; border-bottom: 1px solid var(--border-line);
}
.rank-no {
  width: 28px; height: 28px; display: grid; place-items: center;
  border-radius: 7px; font-weight: 800; font-size: 14px;
  background: var(--bg-elevated); color: var(--text-secondary);
}
.rank-no.top { background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue)); color: #fff; }
.rank-title { flex: 1; color: var(--text-primary); font-size: 14px; }
.rank-heat { color: var(--neon-cyan); font-weight: 700; }
.empty-mini { color: var(--text-muted); font-size: 14px; padding: 12px 0; }

.quick-actions { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.quick-btn {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 18px; border: 1px solid var(--border-line); border-radius: 10px;
  background: var(--bg-elevated); color: var(--text-primary);
  cursor: pointer; font-size: 14px; transition: all 0.2s;
}
.quick-btn:hover { border-color: var(--neon-purple); color: var(--neon-purple); }
.quick-btn.ghost { color: var(--text-secondary); }
</style>
