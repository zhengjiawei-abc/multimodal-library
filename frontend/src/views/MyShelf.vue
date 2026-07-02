<template>
  <div class="shelf-page">
    <div class="page-head">
      <h1 class="neon-title page-title">我的书架</h1>
      <div class="mono-label">MY_SHELF :: UID_{{ userId }}</div>
      <div class="title-underline"></div>
    </div>

    <!-- 统计概览 -->
    <div class="stat-row">
      <div class="stat-box">
        <span class="stat-num cyan">{{ readingBooks.length }}</span>
        <span class="stat-label">在读</span>
      </div>
      <div class="stat-box">
        <span class="stat-num green">{{ finishedBooks.length }}</span>
        <span class="stat-label">读毕</span>
      </div>
      <div class="stat-box">
        <span class="stat-num purple">{{ favoriteBooks.length }}</span>
        <span class="stat-label">收藏</span>
      </div>
      <div class="stat-box">
        <span class="stat-num">{{ shelfBooks.length }}</span>
        <span class="stat-label">书架总数</span>
      </div>
    </div>

    <!-- 分类筛选 -->
    <div class="filter-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        :class="{ active: filter === tab.key }"
        @click="filter = tab.key"
      >
        {{ tab.label }}
        <span class="tab-count">{{ tab.count }}</span>
      </button>
    </div>

    <!-- 书架网格 -->
    <div v-loading="loading" class="shelf-grid">
      <div
        v-for="(book, idx) in shownBooks"
        :key="book.id"
        class="shelf-card fade-in-up"
        :style="{ animationDelay: (idx * 0.05) + 's' }"
      >
        <BookCover :book="book" height="180px" class="shelf-cover" @click="goDetail(book)">
          <button
            class="fav-btn"
            :class="{ on: isFavorite(book.id) }"
            :title="isFavorite(book.id) ? '取消收藏' : '加入收藏'"
            @click.stop="toggleFavorite(book.id)"
          >
            {{ isFavorite(book.id) ? '★' : '☆' }}
          </button>
        </BookCover>

        <div class="shelf-info">
          <h3 class="shelf-title" @click="goDetail(book)">{{ book.title }}</h3>
          <p class="shelf-author">{{ book.author }}</p>
          <div class="shelf-footer">
            <span class="status-badge" :class="book._reading ? 'reading' : 'finished'">
              {{ book._reading ? '在读' : '读毕' }}
            </span>
            <span class="shelf-date mono-label">{{ fmt(book._borrowedAt) }}</span>
          </div>
        </div>
      </div>

      <div v-if="!loading && shownBooks.length === 0" class="empty-state">
        <el-icon :size="48"><Collection /></el-icon>
        <p>{{ emptyText }}</p>
        <button class="browse-btn" @click="$router.push('/')">去书库逛逛</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Collection } from '@element-plus/icons-vue'
import { getUserBorrowRecords, getBooks } from '@/api'
import { ElMessage } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import auth from '@/store/auth'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const bookMap = ref({})
const favorites = ref([])
const filter = ref('all')

const userId = computed(() => auth.state.userId || 1)
const FAV_KEY = computed(() => `shelf_fav_${userId.value}`)

const goDetail = (book) => router.push(`/book/${book.id}`)
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 10) : '')

/* ---------- 书架：由借阅记录聚合，每本书取最近一次借阅 ---------- */
const shelfBooks = computed(() => {
  const seen = new Map()
  const sorted = [...records.value].sort((a, b) =>
    String(b.borrowedAt).localeCompare(String(a.borrowedAt))
  )
  for (const rec of sorted) {
    if (seen.has(rec.bookId)) continue
    const book = bookMap.value[rec.bookId]
    if (!book) continue
    seen.set(rec.bookId, {
      ...book,
      _reading: !rec.returnedAt,
      _borrowedAt: rec.borrowedAt
    })
  }
  return [...seen.values()]
})

const readingBooks = computed(() => shelfBooks.value.filter(b => b._reading))
const finishedBooks = computed(() => shelfBooks.value.filter(b => !b._reading))
const favoriteBooks = computed(() => shelfBooks.value.filter(b => isFavorite(b.id)))

const tabs = computed(() => [
  { key: 'all', label: '全部', count: shelfBooks.value.length },
  { key: 'reading', label: '在读', count: readingBooks.value.length },
  { key: 'finished', label: '读毕', count: finishedBooks.value.length },
  { key: 'favorite', label: '收藏', count: favoriteBooks.value.length }
])

const shownBooks = computed(() => {
  switch (filter.value) {
    case 'reading': return readingBooks.value
    case 'finished': return finishedBooks.value
    case 'favorite': return favoriteBooks.value
    default: return shelfBooks.value
  }
})

const emptyText = computed(() => {
  if (filter.value === 'favorite') return '还没有收藏的图书'
  if (filter.value === 'reading') return '当前没有在读的图书'
  if (filter.value === 'finished') return '还没有读完的图书'
  return '书架空空如也，去借几本书吧'
})

/* ---------- 收藏：本地持久化 ---------- */
const isFavorite = (id) => favorites.value.includes(id)
const toggleFavorite = (id) => {
  const i = favorites.value.indexOf(id)
  if (i >= 0) {
    favorites.value.splice(i, 1)
    ElMessage.info('已取消收藏')
  } else {
    favorites.value.push(id)
    ElMessage.success('已加入收藏')
  }
  localStorage.setItem(FAV_KEY.value, JSON.stringify(favorites.value))
}

const loadFavorites = () => {
  try {
    const raw = localStorage.getItem(FAV_KEY.value)
    favorites.value = raw ? JSON.parse(raw) : []
  } catch (e) {
    favorites.value = []
  }
}

const load = async () => {
  loading.value = true
  try {
    const [recRes, bookRes] = await Promise.all([
      getUserBorrowRecords(userId.value),
      getBooks()
    ])
    records.value = recRes.data || []
    const map = {}
    for (const b of bookRes.data || []) map[b.id] = b
    bookMap.value = map
  } catch (e) {
    ElMessage.error('加载书架失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadFavorites()
  load()
})
</script>

<style scoped>
.shelf-page { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

/* 统计 */
.stat-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 24px; }
.stat-box {
  background: var(--bg-card); border: 1px solid var(--border-line);
  border-radius: 12px; padding: 18px 22px;
  display: flex; flex-direction: column; gap: 6px;
}
.stat-num { font-size: 30px; font-weight: 800; color: var(--text-primary); }
.stat-num.cyan { color: var(--neon-cyan); text-shadow: var(--glow-cyan); }
.stat-num.green { color: var(--neon-green); }
.stat-num.purple { color: var(--neon-purple); }
.stat-label { font-size: 13px; color: var(--text-secondary); }

/* 筛选 */
.filter-tabs { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }
.filter-tabs button {
  padding: 9px 20px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 9px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
  display: flex; align-items: center; gap: 8px;
}
.filter-tabs button.active {
  border-color: var(--neon-cyan);
  color: var(--neon-cyan);
  box-shadow: var(--glow-cyan);
}
.tab-count {
  font-size: 11px; padding: 1px 8px; border-radius: 10px;
  background: rgba(141,162,192,0.15);
}
.filter-tabs button.active .tab-count { background: rgba(45,226,230,0.18); }

/* 网格 */
.shelf-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 22px;
  min-height: 200px;
}
.shelf-card {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.3s;
}
.shelf-card:hover {
  transform: translateY(-6px);
  border-color: var(--border-glow);
  box-shadow: 0 12px 30px rgba(0,0,0,0.5), var(--glow-cyan);
}
.shelf-cover { cursor: pointer; }
.fav-btn {
  position: absolute; top: 10px; right: 10px;
  width: 32px; height: 32px; border-radius: 50%;
  border: none; cursor: pointer;
  background: rgba(4,18,31,0.6);
  color: #ffb347; font-size: 18px; line-height: 1;
  display: grid; place-items: center;
  transition: all 0.2s;
}
.fav-btn:hover { background: rgba(4,18,31,0.85); transform: scale(1.15); }
.fav-btn.on { color: #ffd166; text-shadow: 0 0 10px rgba(255,209,102,0.7); }

.shelf-info { padding: 14px 16px; }
.shelf-title {
  font-size: 16px; font-weight: 700; color: var(--text-primary);
  margin-bottom: 4px; cursor: pointer;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.shelf-title:hover { color: var(--neon-cyan); }
.shelf-author { font-size: 13px; color: var(--text-secondary); margin-bottom: 12px; }
.shelf-footer { display: flex; align-items: center; justify-content: space-between; }
.status-badge { font-size: 11px; padding: 3px 10px; border-radius: 6px; }
.status-badge.reading { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.status-badge.finished { color: var(--neon-green); background: rgba(46,230,160,0.12); }
.shelf-date { font-size: 11px; }

.empty-state {
  grid-column: 1 / -1;
  text-align: center; padding: 60px; color: var(--text-muted);
}
.empty-state p { margin: 16px 0 20px; }
.browse-btn {
  padding: 10px 26px; border: none; border-radius: 9px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f; font-weight: 700; cursor: pointer; transition: all 0.2s;
}
.browse-btn:hover { box-shadow: var(--glow-cyan); }

@media (max-width: 700px) {
  .stat-row { grid-template-columns: repeat(2, 1fr); }
}
</style>
