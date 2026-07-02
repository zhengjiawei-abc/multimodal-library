<template>
  <div class="detail-page">
    <div class="page-head">
      <button class="back-btn" @click="goBack">
        <el-icon><ArrowLeft /></el-icon> 返回
      </button>
      <div class="mono-label">UNIT_DETAIL :: ID_{{ id }}</div>
    </div>

    <div v-loading="loading" class="detail-body">
      <template v-if="book">
        <div class="detail-grid">
          <!-- 封面 -->
          <div class="cover-col">
            <BookCover :book="book" height="380px" class="cover-box" />
            <div class="stock-block">
              <div class="stock-row">
                <span>馆藏总量</span>
                <span class="stock-num">{{ book.totalCopies }}</span>
              </div>
              <div class="stock-row">
                <span>当前可借</span>
                <span class="stock-num" :class="available > 0 ? 'ok' : 'no'">{{ available }}</span>
              </div>
              <div class="stock-row">
                <span>借阅热度</span>
                <span class="stock-num heat">{{ book.borrowCount ?? 0 }}</span>
              </div>
            </div>
            <button
              class="borrow-btn"
              :disabled="available <= 0 || borrowing"
              @click="handleBorrow"
            >
              {{ borrowing ? '处理中...' : (available > 0 ? '借阅此书' : '已借完') }}
            </button>
            <button
              class="reserve-btn"
              :disabled="reserving"
              @click="handleReserve"
            >
              {{ reserving ? '保存中...' : (available > 0 ? '加入心愿提醒' : '预约到书通知') }}
            </button>
          </div>

          <!-- 信息 -->
          <div class="info-col">
            <h1 class="neon-title book-title">{{ book.title }}</h1>
            <div class="book-author">{{ book.author }}</div>

            <div class="meta-tags">
              <span class="meta-tag">ISBN: {{ book.isbn }}</span>
              <span class="meta-tag">{{ book.category }}</span>
            </div>

            <div class="section">
              <div class="section-title">内容简介</div>
              <p class="summary">{{ book.summary || '暂无简介' }}</p>
            </div>

            <div class="section">
              <div class="section-title">详细信息</div>
              <div class="detail-info-grid">
                <div class="info-item">
                  <span class="info-key">书名</span>
                  <span class="info-val">{{ book.title }}</span>
                </div>
                <div class="info-item">
                  <span class="info-key">作者</span>
                  <span class="info-val">{{ book.author || '佚名' }}</span>
                </div>
                <div class="info-item">
                  <span class="info-key">ISBN</span>
                  <span class="info-val mono">{{ book.isbn || '—' }}</span>
                </div>
                <div class="info-item">
                  <span class="info-key">分类</span>
                  <span class="info-val">{{ book.category || '未分类' }}</span>
                </div>
                <div class="info-item">
                  <span class="info-key">馆藏状态</span>
                  <span class="info-val" :class="available > 0 ? 'val-ok' : 'val-no'">
                    {{ available > 0 ? '可借阅' : '已借完' }}
                  </span>
                </div>
                <div class="info-item">
                  <span class="info-key">在借数量</span>
                  <span class="info-val">{{ onLoan }} 册</span>
                </div>
              </div>
            </div>

            <div class="section">
              <div class="section-title">借阅数据</div>
              <div class="stat-tiles">
                <div class="stat-tile">
                  <div class="stat-tile-num">{{ book.borrowCount ?? 0 }}</div>
                  <div class="stat-tile-label">累计借阅</div>
                </div>
                <div class="stat-tile">
                  <div class="stat-tile-num">{{ records.length }}</div>
                  <div class="stat-tile-label">历史记录</div>
                </div>
                <div class="stat-tile">
                  <div class="stat-tile-num heat">{{ onLoan }}</div>
                  <div class="stat-tile-label">当前在借</div>
                </div>
                <div class="stat-tile">
                  <div class="stat-tile-num cyan">{{ popularity }}%</div>
                  <div class="stat-tile-label">在馆率</div>
                </div>
              </div>
            </div>

            <div class="section">
              <div class="section-title">借阅记录</div>
              <div v-if="records.length === 0" class="no-records">暂无借阅记录</div>
              <table v-else class="records-table">
                <thead>
                  <tr><th>记录 ID</th><th>用户 ID</th><th>借出时间</th><th>归还时间</th><th>状态</th></tr>
                </thead>
                <tbody>
                  <tr v-for="r in records" :key="r.id">
                    <td>{{ r.id }}</td>
                    <td>{{ r.userId }}</td>
                    <td>{{ fmt(r.borrowedAt) }}</td>
                    <td>{{ fmt(r.returnedAt) || '—' }}</td>
                    <td>
                      <span class="badge" :class="r.returnedAt ? 'returned' : 'active'">
                        {{ r.returnedAt ? '已归还' : '借阅中' }}
                      </span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </template>

      <div v-else-if="!loading" class="empty-state">
        <el-icon :size="48"><Box /></el-icon>
        <p>未找到该图书</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Box } from '@element-plus/icons-vue'
import { getBookById, getBookBorrowRecords, borrowBook } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'
import BookCover from '@/components/BookCover.vue'
import { reserveBook } from '@/utils/readerFeatures'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const book = ref(null)
const records = ref([])
const loading = ref(false)
const borrowing = ref(false)
const reserving = ref(false)

const available = computed(() => book.value?.availableCopies ?? 0)

// 在借数量 = 总量 - 可借
const onLoan = computed(() => {
  const total = book.value?.totalCopies ?? 0
  return Math.max(0, total - available.value)
})

// 在馆率 = 可借 / 总量
const popularity = computed(() => {
  const total = book.value?.totalCopies ?? 0
  if (total <= 0) return 0
  return Math.round((available.value / total) * 100)
})

const fmt = (s) => {
  if (!s) return ''
  return String(s).replace('T', ' ').slice(0, 19)
}

const goBack = () => router.back()

const load = async () => {
  loading.value = true
  try {
    const { data } = await getBookById(id)
    book.value = data
    try {
      const res = await getBookBorrowRecords(id)
      records.value = res.data || []
    } catch (e) {
      records.value = []
    }
  } catch (e) {
    ElMessage.error('加载图书详情失败')
  } finally {
    loading.value = false
  }
}

const handleBorrow = async () => {
  if (!auth.isLoggedIn.value) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  borrowing.value = true
  try {
    await borrowBook(auth.state.userId, book.value.id)
    ElMessage.success(`《${book.value.title}》借阅成功`)
    book.value.availableCopies = Math.max(0, available.value - 1)
    book.value.borrowCount = (book.value.borrowCount ?? 0) + 1
    load()
  } catch (e) {
    ElMessage.error('借阅失败：' + (e.response?.data?.message || e.message))
  } finally {
    borrowing.value = false
  }
}

const handleReserve = () => {
  if (!auth.isLoggedIn.value) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!book.value) return
  reserving.value = true
  const created = reserveBook(auth.state.userId, book.value)
  reserving.value = false
  if (created) {
    ElMessage.success(available.value > 0 ? '已加入心愿提醒' : '已加入预约队列')
  } else {
    ElMessage.info('这本书已经在你的预约队列中')
  }
}

onMounted(load)
</script>

<style scoped>
.detail-page { padding: 28px 36px; }
.page-head {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 24px;
}
.back-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 8px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
}
.back-btn:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }

.detail-grid {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 36px;
}

.cover-box {
  height: 380px;
  border-radius: 14px;
  position: relative;
  border: 1px solid var(--border-line);
  display: flex;
  align-items: flex-end;
  padding: 16px;
}
.cover-category {
  font-size: 12px;
  padding: 4px 12px;
  background: rgba(45,226,230,0.2);
  border: 1px solid var(--neon-cyan);
  border-radius: 6px;
  color: var(--neon-cyan);
}

.stock-block {
  margin: 20px 0;
  padding: 18px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
}
.stock-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  color: var(--text-secondary);
  font-size: 14px;
}
.stock-num { font-weight: 800; color: var(--text-primary); }
.stock-num.ok { color: var(--neon-green); }
.stock-num.no { color: var(--text-muted); }
.stock-num.heat { color: var(--neon-cyan); }

.borrow-btn {
  width: 100%;
  padding: 14px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-weight: 700;
  font-size: 15px;
  cursor: pointer;
  transition: all 0.2s;
}
.borrow-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.borrow-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.reserve-btn {
  width: 100%;
  margin-top: 12px;
  padding: 12px;
  border-radius: 10px;
  border: 1px solid var(--border-line);
  background: var(--bg-card);
  color: var(--text-primary);
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
}
.reserve-btn:hover:not(:disabled) { border-color: var(--neon-cyan); color: var(--neon-cyan); box-shadow: var(--glow-cyan); }
.reserve-btn:disabled { opacity: 0.45; cursor: not-allowed; }

.book-title { font-size: 34px; font-weight: 800; margin-bottom: 10px; }
.book-author { font-size: 16px; color: var(--text-secondary); margin-bottom: 18px; }

.meta-tags { display: flex; gap: 12px; margin-bottom: 28px; flex-wrap: wrap; }
.meta-tag {
  font-size: 13px;
  padding: 5px 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 8px;
  color: var(--text-secondary);
}

.section { margin-bottom: 28px; }
.section-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--neon-cyan);
  margin-bottom: 12px;
  padding-left: 10px;
  border-left: 3px solid var(--neon-cyan);
}
.summary { color: var(--text-secondary); line-height: 1.8; font-size: 15px; }

/* 详细信息网格 */
.detail-info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 1px;
  background: var(--border-line);
  border: 1px solid var(--border-line);
  border-radius: 10px;
  overflow: hidden;
}
.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 13px 16px;
  background: var(--bg-card);
}
.info-key { font-size: 13px; color: var(--text-muted); flex-shrink: 0; }
.info-val {
  font-size: 14px; color: var(--text-primary); font-weight: 600;
  text-align: right; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.info-val.mono { font-family: 'Courier New', monospace; font-weight: 500; }
.info-val.val-ok { color: var(--neon-green); }
.info-val.val-no { color: var(--text-muted); }

/* 借阅数据磁贴 */
.stat-tiles {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
.stat-tile {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 10px;
  padding: 16px 12px;
  text-align: center;
}
.stat-tile-num { font-size: 26px; font-weight: 800; color: var(--text-primary); }
.stat-tile-num.heat { color: var(--neon-pink); }
.stat-tile-num.cyan { color: var(--neon-cyan); }
.stat-tile-label { font-size: 12px; color: var(--text-muted); margin-top: 6px; }

.records-table { width: 100%; border-collapse: collapse; }
.records-table th, .records-table td {
  text-align: left;
  padding: 10px 14px;
  border-bottom: 1px solid var(--border-line);
  font-size: 13px;
}
.records-table th { color: var(--text-muted); font-weight: 600; }
.records-table td { color: var(--text-secondary); }
.badge { font-size: 12px; padding: 3px 10px; border-radius: 6px; }
.badge.active { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.badge.returned { color: var(--neon-green); background: rgba(46,230,160,0.12); }
.no-records { color: var(--text-muted); font-size: 14px; padding: 12px 0; }

.empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
.empty-state p { margin-top: 16px; }
</style>
