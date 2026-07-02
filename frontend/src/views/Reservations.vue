<template>
  <div class="reservations-page">
    <div class="page-head">
      <h1 class="neon-title page-title">我的预约</h1>
      <div class="mono-label">RESERVATION_QUEUE :: UID_{{ userId }}</div>
      <div class="title-underline"></div>
    </div>

    <div class="toolbar">
      <div class="toolbar-copy">缺货图书可在详情页加入预约队列，系统会保留本地提醒。</div>
      <button class="primary-btn" @click="$router.push('/')">继续找书</button>
    </div>

    <div class="queue-list">
      <div v-for="item in reservations" :key="item.id" class="queue-row">
        <BookCover :book="{ ...item, id: item.bookId }" height="92px" class="queue-cover" @click="goDetail(item.bookId)" />
        <div class="queue-main">
          <div class="queue-title" @click="goDetail(item.bookId)">{{ item.title }}</div>
          <div class="queue-meta">{{ item.author || '佚名' }} · {{ item.category || '未分类' }}</div>
          <div class="queue-time mono-label">预约时间 {{ fmt(item.createdAt) }}</div>
        </div>
        <span class="badge">等待通知</span>
        <button class="cancel-btn" @click="cancel(item.id)">取消</button>
      </div>

      <div v-if="reservations.length === 0" class="empty-state">
        <el-icon :size="48"><Bell /></el-icon>
        <p>暂无预约记录</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Bell } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'
import BookCover from '@/components/BookCover.vue'
import { cancelReservation, loadList } from '@/utils/readerFeatures'

const router = useRouter()
const reservations = ref([])
const userId = computed(() => auth.state.userId || 1)

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
const goDetail = (id) => router.push(`/book/${id}`)
const load = () => {
  reservations.value = loadList('reservations', userId.value).filter(item => item.status === 'waiting')
}
const cancel = (id) => {
  cancelReservation(userId.value, id)
  ElMessage.success('已取消预约')
  load()
}

onMounted(load)
</script>

<style scoped>
.reservations-page { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline { height: 2px; width: 100%; margin-top: 16px; background: linear-gradient(90deg, var(--neon-cyan), transparent); }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 16px 20px; margin-bottom: 18px; background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 12px; }
.toolbar-copy { color: var(--text-secondary); font-size: 14px; }
.primary-btn, .cancel-btn { border: none; border-radius: 8px; font-weight: 700; cursor: pointer; }
.primary-btn { padding: 10px 20px; background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue)); color: #04121f; }
.queue-list { display: flex; flex-direction: column; gap: 12px; }
.queue-row { display: flex; align-items: center; gap: 16px; padding: 14px 18px; background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 12px; }
.queue-row:hover { border-color: var(--border-glow); box-shadow: var(--glow-cyan); }
.queue-cover { width: 66px; flex-shrink: 0; border-radius: 8px; cursor: pointer; }
.queue-main { flex: 1; min-width: 0; }
.queue-title { color: var(--text-primary); font-size: 17px; font-weight: 700; cursor: pointer; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.queue-title:hover { color: var(--neon-cyan); }
.queue-meta { color: var(--text-secondary); font-size: 13px; margin: 6px 0; }
.queue-time { font-size: 12px; }
.badge { color: var(--neon-cyan); background: rgba(45,226,230,0.12); border-radius: 6px; padding: 5px 11px; font-size: 12px; white-space: nowrap; }
.cancel-btn { padding: 8px 16px; color: #ff4d6d; background: rgba(255,77,109,0.12); border: 1px solid rgba(255,77,109,0.35); }
.empty-state { text-align: center; padding: 70px 0; color: var(--text-muted); }
.empty-state p { margin-top: 14px; }
@media (max-width: 700px) {
  .toolbar, .queue-row { align-items: flex-start; flex-direction: column; }
}
</style>
