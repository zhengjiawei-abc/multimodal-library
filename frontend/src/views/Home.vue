<template>
  <div class="home-page">
    <!-- 分类切换条 -->
    <div class="category-bar">
      <button
        v-for="cat in categories"
        :key="cat.key"
        class="category-chip"
        :class="{ active: activeCategory === cat.key }"
        @click="activeCategory = cat.key"
      >
        <el-icon><component :is="cat.icon" /></el-icon>
        <span>{{ cat.label }}</span>
      </button>
    </div>

    <!-- 标题区 -->
    <div class="page-head">
      <h1 class="neon-title page-title">{{ currentCategoryLabel }}</h1>
      <div class="mono-label">SYSTEM_CATEGORY_SCAN: {{ currentCategoryCode }}</div>
      <div class="title-underline"></div>
    </div>

    <!-- 图书卡片网格 -->
    <div v-loading="loading" class="book-grid">
      <div
        v-for="(book, idx) in filteredBooks"
        :key="book.id"
        class="book-card fade-in-up"
        :style="{ animationDelay: (idx * 0.05) + 's' }"
      >
        <BookCover :book="book" height="200px" class="book-cover" @click="goDetail(book)" />

        <div class="book-info">
          <div class="book-unit-id mono-label">单元 ID: {{ book.id }}</div>
          <h3 class="book-title" @click="goDetail(book)">{{ book.title }}</h3>
          <p class="book-author">{{ book.author }}</p>

          <div class="book-meta">
            <span class="meta-label">借阅热度</span>
            <span class="meta-value">{{ book.borrowCount ?? book.borrow_count ?? 0 }}</span>
          </div>

          <div class="book-footer">
            <span
              class="stock-badge"
              :class="availableOf(book) > 0 ? 'in-stock' : 'out-stock'"
            >
              {{ availableOf(book) > 0 ? `可借 ${availableOf(book)}` : '已借完' }}
            </span>
            <button
              class="borrow-btn"
              :disabled="availableOf(book) <= 0 || borrowing === book.id"
              @click="handleBorrow(book)"
            >
              {{ borrowing === book.id ? '处理中...' : '借阅' }}
            </button>
          </div>
        </div>
      </div>

      <div v-if="!loading && filteredBooks.length === 0" class="empty-state">
        <el-icon :size="48"><Box /></el-icon>
        <p>该分类暂无馆藏单元</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Grid, Reading, Notebook, Cpu, Star, Box,
  Collection, MagicStick
} from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { getBooks, borrowBook } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'
import BookCover from '@/components/BookCover.vue'

const router = useRouter()
const books = ref([])
const loading = ref(false)
const borrowing = ref(null)
const activeCategory = ref('all')

const goDetail = (book) => router.push(`/book/${book.id}`)

// 分类定义（key 匹配后端 category 字段的关键词）
const categories = [
  { key: 'all', label: '全部馆藏', code: 'ALL_UNITS', icon: Grid },
  { key: '文学', label: '文学小说', code: 'LITERATURE', icon: Reading },
  { key: '技术', label: '科技计算', code: 'TECHNOLOGY', icon: Cpu },
  { key: '历史', label: '历史人文', code: 'HISTORY', icon: Notebook },
  { key: '艺术', label: '艺术设计', code: 'ART', icon: MagicStick },
  { key: '科普', label: '科学科普', code: 'SCIENCE', icon: Collection }
]

const currentCategoryLabel = computed(() =>
  categories.find(c => c.key === activeCategory.value)?.label || '全部馆藏'
)
const currentCategoryCode = computed(() =>
  categories.find(c => c.key === activeCategory.value)?.code || 'ALL_UNITS'
)

const filteredBooks = computed(() => {
  if (activeCategory.value === 'all') return books.value
  return books.value.filter(b => (b.category || '').includes(activeCategory.value))
})

const availableOf = (book) => book.availableCopies ?? book.available_copies ?? 0

const loadBooks = async () => {
  loading.value = true
  try {
    const { data } = await getBooks()
    books.value = data || []
  } catch (error) {
    ElMessage.error('加载馆藏失败：' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const handleBorrow = async (book) => {
  if (!auth.isLoggedIn.value) {
    ElMessage.warning('请先登录后再借阅')
    router.push({ path: '/login', query: { redirect: '/' } })
    return
  }
  borrowing.value = book.id
  try {
    await borrowBook(auth.state.userId, book.id)
    ElMessage.success(`《${book.title}》借阅成功`)
    if (book.availableCopies != null) book.availableCopies--
    else if (book.available_copies != null) book.available_copies--
  } catch (error) {
    ElMessage.error('借阅失败：' + (error.response?.data?.message || error.message))
  } finally {
    borrowing.value = null
  }
}

onMounted(loadBooks)
</script>

<style scoped>
.home-page { padding: 28px 36px; }

/* 分类切换条 */
.category-bar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 28px;
}
.category-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 18px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 10px;
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: all 0.25s;
}
.category-chip:hover { border-color: var(--neon-cyan); color: var(--text-primary); }
.category-chip.active {
  background: linear-gradient(135deg, rgba(45,226,230,0.18), rgba(58,134,255,0.18));
  border-color: var(--neon-cyan);
  color: var(--neon-cyan);
  box-shadow: var(--glow-cyan);
}

/* 标题区 */
.page-head { margin-bottom: 28px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px;
  width: 100%;
  margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

/* 卡片网格 */
.book-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 24px;
  min-height: 200px;
}

.book-card {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.3s;
}
.book-card:hover {
  transform: translateY(-6px);
  border-color: var(--border-glow);
  box-shadow: 0 12px 30px rgba(0,0,0,0.5), var(--glow-cyan);
}

.book-cover {
  height: 200px;
  position: relative;
  background: var(--bg-elevated);
  cursor: pointer;
}
.book-cover-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(10,14,26,0.85), transparent 60%);
  display: flex;
  align-items: flex-end;
  padding: 12px;
}
.book-category-tag {
  font-size: 12px;
  padding: 3px 10px;
  background: rgba(45,226,230,0.2);
  border: 1px solid var(--neon-cyan);
  border-radius: 6px;
  color: var(--neon-cyan);
}

.book-info { padding: 16px; }
.book-unit-id { margin-bottom: 8px; }
.book-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.book-author { font-size: 13px; color: var(--text-secondary); margin-bottom: 14px; }

.book-meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 14px;
}
.meta-label { font-size: 13px; color: var(--text-muted); }
.meta-value {
  font-size: 22px;
  font-weight: 800;
  color: var(--neon-cyan);
  text-shadow: var(--glow-cyan);
}

.book-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stock-badge { font-size: 12px; padding: 4px 10px; border-radius: 6px; }
.in-stock { color: var(--neon-green); background: rgba(46,230,160,0.12); }
.out-stock { color: var(--text-muted); background: rgba(90,107,133,0.12); }

.borrow-btn {
  padding: 8px 20px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
}
.borrow-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.borrow-btn:disabled { opacity: 0.4; cursor: not-allowed; }

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px;
  color: var(--text-muted);
}
.empty-state p { margin-top: 16px; }
</style>
