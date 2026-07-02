<template>
  <div class="profile-page">
    <div class="page-head">
      <h1 class="neon-title page-title">个人中心</h1>
      <div class="mono-label">USER_PROFILE :: UID_{{ auth.state.userId }}</div>
      <div class="title-underline"></div>
    </div>

    <div class="profile-grid">
      <!-- 左列：账户信息 + 快捷操作 -->
      <div class="left-col">
        <!-- 账户信息 -->
        <div class="info-card">
          <div class="avatar">{{ initial }}</div>
          <div class="level-badge" :style="{ color: level.color, borderColor: level.color }">
            {{ level.name }}
          </div>
          <div class="info-rows">
            <div class="info-row">
              <span class="info-label">用户名</span>
              <span class="info-value">{{ auth.state.username }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">用户 ID</span>
              <span class="info-value">{{ auth.state.userId }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">角色</span>
              <span class="role-chip" :class="{ admin: auth.isAdmin.value }">
                {{ auth.isAdmin.value ? '管理员' : '读者' }}
              </span>
            </div>
            <div class="info-row">
              <span class="info-label">阅读积分</span>
              <span class="info-value points">{{ points }}</span>
            </div>
          </div>

          <!-- 升级进度条 -->
          <div class="level-progress">
            <div class="lp-head">
              <span>{{ level.name }}</span>
              <span v-if="level.next">距 {{ level.next }} 还需 {{ level.remain }} 本</span>
              <span v-else>已达最高等级</span>
            </div>
            <div class="lp-bar">
              <div class="lp-fill" :style="{ width: level.progress + '%', background: level.color }"></div>
            </div>
          </div>

          <button v-if="auth.isAdmin.value" class="admin-entry" @click="$router.push('/admin')">
            进入管理控制台
          </button>
        </div>

        <!-- 快捷操作 -->
        <div class="quick-card">
          <div class="section-title">快捷操作</div>
          <button class="quick-item" @click="$router.push('/my-borrows')">
            <span class="qi-icon">📚</span>
            <span class="qi-text">我的借阅</span>
            <span class="qi-arrow">›</span>
          </button>
          <button class="quick-item" @click="$router.push('/my-shelf')">
            <span class="qi-icon">📖</span>
            <span class="qi-text">我的书架</span>
            <span class="qi-arrow">›</span>
          </button>
          <button class="quick-item" @click="$router.push('/reservations')">
            <span class="qi-icon">⏱</span>
            <span class="qi-text">我的预约</span>
            <span class="qi-arrow">›</span>
          </button>
          <button class="quick-item" @click="$router.push('/reading-plan')">
            <span class="qi-icon">◎</span>
            <span class="qi-text">阅读计划</span>
            <span class="qi-arrow">›</span>
          </button>
          <button class="quick-item danger" @click="doLogout">
            <span class="qi-icon">⎋</span>
            <span class="qi-text">退出登录</span>
            <span class="qi-arrow">›</span>
          </button>
        </div>
      </div>

      <!-- 右列：统计 + 近期活动 + 修改密码 -->
      <div class="right-col">
        <!-- 阅读统计 -->
        <div class="stat-row">
          <div class="stat-box">
            <span class="stat-num">{{ stats.total }}</span>
            <span class="stat-label">累计借阅</span>
          </div>
          <div class="stat-box">
            <span class="stat-num cyan">{{ stats.active }}</span>
            <span class="stat-label">借阅中</span>
          </div>
          <div class="stat-box">
            <span class="stat-num green">{{ stats.returned }}</span>
            <span class="stat-label">已归还</span>
          </div>
          <div class="stat-box">
            <span class="stat-num purple">{{ stats.thisMonth }}</span>
            <span class="stat-label">本月借阅</span>
          </div>
        </div>

        <!-- 近期活动 -->
        <div class="form-card">
          <div class="section-title">近期借阅活动</div>
          <div v-loading="loadingRecords" class="activity-list">
            <div
              v-for="(rec, idx) in recentRecords"
              :key="rec.id"
              class="activity-row fade-in-up"
              :style="{ animationDelay: (idx * 0.05) + 's' }"
            >
              <div class="act-cover" :style="coverStyle(rec)"></div>
              <div class="act-body">
                <div class="act-title">{{ titleOf(rec) }}</div>
                <div class="act-meta mono-label">借出 {{ fmt(rec.borrowedAt) }}</div>
              </div>
              <span class="badge" :class="rec.returnedAt ? 'returned' : 'active'">
                {{ rec.returnedAt ? '已归还' : '借阅中' }}
              </span>
            </div>
            <div v-if="!loadingRecords && recentRecords.length === 0" class="empty-mini">
              暂无借阅记录，去书库逛逛吧
            </div>
          </div>
        </div>

        <!-- 修改密码 -->
        <div class="form-card">
          <div class="section-title">修改密码</div>
          <form class="pw-form" @submit.prevent="changePassword">
            <div class="field">
              <label>新密码</label>
              <input v-model="newPassword" type="password" autocomplete="new-password" placeholder="请输入新密码" />
              <div v-if="newPassword" class="pw-strength">
                <div class="pw-bar" :style="{ width: pwStrength.pct + '%', background: pwStrength.color }"></div>
                <span :style="{ color: pwStrength.color }">{{ pwStrength.label }}</span>
              </div>
            </div>
            <div class="field">
              <label>确认新密码</label>
              <input v-model="confirmPassword" type="password" autocomplete="new-password" placeholder="请再次输入新密码" />
            </div>
            <button class="submit-btn" type="submit" :disabled="busy">
              {{ busy ? '提交中...' : '更新密码' }}
            </button>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { forgotPassword, getUserBorrowRecords, getBooks } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'

const router = useRouter()

const newPassword = ref('')
const confirmPassword = ref('')
const busy = ref(false)

const records = ref([])
const bookMap = ref({})
const loadingRecords = ref(false)

const initial = computed(() => (auth.state.username || '?').charAt(0).toUpperCase())

/* ---------- 阅读统计 ---------- */
const stats = computed(() => {
  const list = records.value
  const now = new Date()
  const thisMonth = list.filter(r => {
    const d = new Date(r.borrowedAt)
    return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()
  }).length
  return {
    total: list.length,
    active: list.filter(r => !r.returnedAt).length,
    returned: list.filter(r => r.returnedAt).length,
    thisMonth
  }
})

/* ---------- 阅读积分：每本 +10，已归还额外 +5 ---------- */
const points = computed(() => stats.value.total * 10 + stats.value.returned * 5)

/* ---------- 阅读等级 ---------- */
const LEVELS = [
  { name: '书海新手', min: 0, color: '#8da2c0' },
  { name: '书虫', min: 3, color: '#2de2e6' },
  { name: '博览者', min: 8, color: '#3a86ff' },
  { name: '藏书家', min: 15, color: '#b14aed' },
  { name: '书院大师', min: 30, color: '#ffb347' }
]
const level = computed(() => {
  const t = stats.value.total
  let cur = LEVELS[0]
  let idx = 0
  for (let i = 0; i < LEVELS.length; i++) {
    if (t >= LEVELS[i].min) { cur = LEVELS[i]; idx = i }
  }
  const nextLv = LEVELS[idx + 1]
  if (!nextLv) {
    return { ...cur, next: null, remain: 0, progress: 100 }
  }
  const span = nextLv.min - cur.min
  const done = t - cur.min
  return {
    ...cur,
    next: nextLv.name,
    remain: nextLv.min - t,
    progress: Math.min(100, Math.round((done / span) * 100))
  }
})

/* ---------- 近期活动 ---------- */
const recentRecords = computed(() =>
  [...records.value]
    .sort((a, b) => String(b.borrowedAt).localeCompare(String(a.borrowedAt)))
    .slice(0, 5)
)

const gradients = [
  'linear-gradient(135deg, #1a2a6c, #2de2e6)',
  'linear-gradient(135deg, #41295a, #b14aed)',
  'linear-gradient(135deg, #0f2027, #3a86ff)',
  'linear-gradient(135deg, #16222a, #2ee6a0)',
  'linear-gradient(135deg, #42275a, #ff4d6d)'
]
const titleOf = (rec) => bookMap.value[rec.bookId]?.title || `图书 #${rec.bookId}`
const coverStyle = (rec) => {
  const url = bookMap.value[rec.bookId]?.coverUrl
  if (url) return { backgroundImage: `url(${url})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  return { background: gradients[rec.bookId % gradients.length] }
}
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')

/* ---------- 密码强度 ---------- */
const pwStrength = computed(() => {
  const v = newPassword.value
  let score = 0
  if (v.length >= 6) score++
  if (v.length >= 10) score++
  if (/[A-Z]/.test(v) && /[a-z]/.test(v)) score++
  if (/\d/.test(v)) score++
  if (/[^A-Za-z0-9]/.test(v)) score++
  if (score <= 1) return { pct: 33, color: '#ff4d6d', label: '弱' }
  if (score <= 3) return { pct: 66, color: '#ffb347', label: '中' }
  return { pct: 100, color: '#2ee6a0', label: '强' }
})

/* ---------- 数据加载 ---------- */
const load = async () => {
  const uid = auth.state.userId
  if (!uid) return
  loadingRecords.value = true
  try {
    const [recRes, bookRes] = await Promise.all([
      getUserBorrowRecords(uid),
      getBooks()
    ])
    records.value = recRes.data || []
    const map = {}
    for (const b of bookRes.data || []) map[b.id] = b
    bookMap.value = map
  } catch (e) {
    ElMessage.error('加载借阅数据失败：' + (e.message || '网络错误'))
  } finally {
    loadingRecords.value = false
  }
}

const changePassword = async () => {
  if (!newPassword.value) {
    ElMessage.warning('请输入新密码')
    return
  }
  if (newPassword.value.length < 6) {
    ElMessage.warning('密码长度至少 6 位')
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  busy.value = true
  try {
    await forgotPassword(auth.state.username, newPassword.value)
    ElMessage.success('密码已更新，请牢记新密码')
    newPassword.value = ''
    confirmPassword.value = ''
  } catch (e) {
    ElMessage.error('修改失败：' + (e.response?.data?.message || e.message))
  } finally {
    busy.value = false
  }
}

const doLogout = () => {
  auth.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(load)
</script>

<style scoped>
.profile-page { padding: 28px 36px; }
.page-head { margin-bottom: 28px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

.profile-grid {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 24px;
  align-items: start;
}
.left-col, .right-col { display: flex; flex-direction: column; gap: 24px; }

.info-card, .form-card, .quick-card {
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 14px;
  padding: 28px;
}
.avatar {
  width: 72px; height: 72px;
  margin: 0 auto 14px;
  display: grid; place-items: center;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-size: 32px; font-weight: 800;
  box-shadow: var(--glow-cyan);
}
.level-badge {
  display: block; width: fit-content; margin: 0 auto 20px;
  font-size: 12px; font-weight: 700;
  padding: 3px 14px; border-radius: 20px;
  border: 1px solid; background: rgba(255,255,255,0.04);
}
.info-rows { display: flex; flex-direction: column; gap: 14px; }
.info-row { display: flex; justify-content: space-between; align-items: center; }
.info-label { font-size: 13px; color: var(--text-muted); }
.info-value { font-size: 14px; color: var(--text-primary); font-weight: 600; }
.info-value.points { color: var(--neon-cyan); text-shadow: var(--glow-cyan); }
.role-chip {
  font-size: 11px; padding: 2px 10px; border-radius: 6px;
  background: rgba(141,162,192,0.15); color: var(--text-secondary);
}
.role-chip.admin {
  background: rgba(177,74,237,0.18);
  color: var(--neon-purple);
  border: 1px solid var(--neon-purple);
}

.level-progress { margin-top: 20px; }
.lp-head {
  display: flex; justify-content: space-between;
  font-size: 11px; color: var(--text-muted); margin-bottom: 7px;
}
.lp-bar { height: 6px; border-radius: 4px; background: var(--bg-elevated); overflow: hidden; }
.lp-fill { height: 100%; border-radius: 4px; transition: width 0.5s ease; }

.admin-entry {
  width: 100%; margin-top: 24px; padding: 11px;
  border: 1px solid var(--neon-purple); border-radius: 9px;
  background: rgba(177,74,237,0.12); color: var(--neon-purple);
  cursor: pointer; font-weight: 600; transition: all 0.2s;
}
.admin-entry:hover { background: rgba(177,74,237,0.22); }

/* 快捷操作 */
.quick-item {
  width: 100%; display: flex; align-items: center; gap: 12px;
  padding: 12px 14px; margin-top: 10px;
  background: var(--bg-elevated); border: 1px solid var(--border-line);
  border-radius: 10px; color: var(--text-primary); cursor: pointer;
  transition: all 0.2s; text-align: left;
}
.quick-item:first-of-type { margin-top: 4px; }
.quick-item:hover { border-color: var(--border-glow); box-shadow: var(--glow-cyan); }
.quick-item.danger:hover { border-color: #ff4d6d; box-shadow: 0 0 12px rgba(255,77,109,0.35); }
.qi-icon { font-size: 18px; }
.qi-text { flex: 1; font-size: 14px; font-weight: 600; }
.qi-arrow { color: var(--text-muted); font-size: 20px; }

/* 统计 */
.stat-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.stat-box {
  background: var(--bg-card); border: 1px solid var(--border-line);
  border-radius: 12px; padding: 18px 20px;
  display: flex; flex-direction: column; gap: 6px;
}
.stat-num { font-size: 30px; font-weight: 800; color: var(--text-primary); }
.stat-num.cyan { color: var(--neon-cyan); text-shadow: var(--glow-cyan); }
.stat-num.green { color: var(--neon-green); }
.stat-num.purple { color: var(--neon-purple); }
.stat-label { font-size: 12px; color: var(--text-secondary); }

/* 近期活动 */
.section-title {
  font-size: 15px; font-weight: 700;
  color: var(--neon-cyan); margin-bottom: 20px;
  padding-left: 10px; border-left: 3px solid var(--neon-cyan);
}
.activity-list { display: flex; flex-direction: column; gap: 10px; min-height: 40px; }
.activity-row {
  display: flex; align-items: center; gap: 14px;
  padding: 10px 14px; background: var(--bg-elevated);
  border: 1px solid var(--border-line); border-radius: 10px;
  transition: all 0.2s;
}
.activity-row:hover { border-color: var(--border-glow); }
.act-cover { width: 38px; height: 52px; border-radius: 5px; flex-shrink: 0; }
.act-body { flex: 1; }
.act-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 4px; }
.act-meta { font-size: 11px; }
.badge { font-size: 11px; padding: 4px 10px; border-radius: 6px; white-space: nowrap; }
.badge.active { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.badge.returned { color: var(--text-muted); background: rgba(90,107,133,0.12); }
.empty-mini { color: var(--text-muted); font-size: 13px; padding: 12px 0; text-align: center; }

/* 修改密码 */
.pw-form { display: flex; flex-direction: column; gap: 16px; max-width: 380px; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field label { font-size: 13px; color: var(--text-secondary); }
.field input {
  padding: 11px 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 9px;
  color: var(--text-primary);
  font-size: 14px; outline: none;
  transition: border-color 0.2s;
}
.field input:focus { border-color: var(--neon-cyan); }
.pw-strength { display: flex; align-items: center; gap: 8px; font-size: 11px; }
.pw-strength .pw-bar { height: 4px; border-radius: 3px; flex: 1; max-width: 200px; transition: all 0.3s; }
.submit-btn {
  margin-top: 8px; padding: 12px;
  border: none; border-radius: 10px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f; font-size: 15px; font-weight: 700;
  cursor: pointer; transition: all 0.2s;
}
.submit-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }

@media (max-width: 900px) {
  .profile-grid { grid-template-columns: 1fr; }
  .stat-row { grid-template-columns: repeat(2, 1fr); }
}
</style>
