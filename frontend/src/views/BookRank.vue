<template>
  <div class="rank-page">
    <div class="page-head">
      <h1 class="neon-title page-title">热门借阅榜单</h1>
      <div class="mono-label">SYSTEM_RANK_SCAN :: TOP_10_UNITS</div>
      <div class="title-underline"></div>
    </div>

    <div v-loading="loading" class="rank-list">
      <div
        v-for="(book, idx) in topBooks"
        :key="book.id"
        class="rank-row fade-in-up"
        :style="{ animationDelay: (idx * 0.05) + 's' }"
      >
        <div class="rank-no" :class="{ top3: idx < 3 }">{{ idx + 1 }}</div>
        <div class="rank-body">
          <div class="rank-title">{{ book.title }}</div>
          <div class="rank-sub">{{ book.author }} · {{ book.category }}</div>
        </div>
        <div class="rank-heat">
          <div class="heat-bar">
            <div class="heat-fill" :style="{ width: heatWidth(book) + '%' }"></div>
          </div>
          <span class="heat-val">{{ borrowCountOf(book) }}</span>
        </div>
      </div>

      <div v-if="!loading && topBooks.length === 0" class="empty-state">
        <el-icon :size="48"><Histogram /></el-icon>
        <p>暂无借阅数据</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Histogram } from '@element-plus/icons-vue'
import { getTopBooks } from '@/api'
import { ElMessage } from 'element-plus'

const topBooks = ref([])
const loading = ref(false)

const borrowCountOf = (b) => b.borrowCount ?? b.borrow_count ?? 0
const maxCount = computed(() => Math.max(1, ...topBooks.value.map(borrowCountOf)))
const heatWidth = (b) => Math.round((borrowCountOf(b) / maxCount.value) * 100)

const load = async () => {
  loading.value = true
  try {
    const { data } = await getTopBooks()
    topBooks.value = data || []
  } catch (e) {
    ElMessage.error('加载榜单失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rank-page { padding: 28px 36px; }
.page-head { margin-bottom: 28px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

.rank-list { display: flex; flex-direction: column; gap: 14px; }
.rank-row {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 18px 24px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 12px;
  transition: all 0.25s;
}
.rank-row:hover {
  border-color: var(--border-glow);
  box-shadow: var(--glow-cyan);
  transform: translateX(4px);
}
.rank-no {
  width: 44px; height: 44px;
  display: grid; place-items: center;
  border-radius: 10px;
  font-size: 20px; font-weight: 800;
  background: var(--bg-elevated);
  color: var(--text-secondary);
}
.rank-no.top3 {
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  box-shadow: var(--glow-cyan);
}
.rank-body { flex: 1; }
.rank-title { font-size: 17px; font-weight: 700; color: var(--text-primary); }
.rank-sub { font-size: 13px; color: var(--text-secondary); margin-top: 4px; }
.rank-heat { display: flex; align-items: center; gap: 12px; width: 220px; }
.heat-bar {
  flex: 1; height: 8px; border-radius: 4px;
  background: var(--bg-elevated); overflow: hidden;
}
.heat-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--neon-blue), var(--neon-cyan));
  border-radius: 4px;
  transition: width 0.6s ease;
}
.heat-val {
  font-size: 18px; font-weight: 800;
  color: var(--neon-cyan); min-width: 40px; text-align: right;
}
.empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
.empty-state p { margin-top: 16px; }
</style>
