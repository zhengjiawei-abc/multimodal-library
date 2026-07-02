<template>
  <div class="admin-users">
    <div class="page-head">
      <h1 class="neon-title page-title">用户管理</h1>
      <div class="mono-label">USER_MANAGEMENT :: ACCOUNT_REGISTRY</div>
      <div class="title-underline"></div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">注册用户</div>
        <div class="stat-value">{{ users.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">管理员</div>
        <div class="stat-value purple">{{ adminCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">读者</div>
        <div class="stat-value cyan">{{ readerCount }}</div>
      </div>
    </div>

    <div class="toolbar">
      <button class="primary-btn" @click="openCreate">
        <el-icon><Plus /></el-icon> 新增用户
      </button>
      <button class="ghost-btn" @click="load">
        <el-icon><Refresh /></el-icon> 刷新
      </button>
      <button class="ghost-btn" @click="exportUsers">
        <el-icon><Download /></el-icon> 导出
      </button>
      <div class="filter-tabs">
        <button :class="{ active: roleFilter === 'all' }" @click="roleFilter = 'all'">全部</button>
        <button :class="{ active: roleFilter === 'reader' }" @click="roleFilter = 'reader'">读者</button>
        <button :class="{ active: roleFilter === 'admin' }" @click="roleFilter = 'admin'">管理员</button>
        <button :class="{ active: roleFilter === 'active' }" @click="roleFilter = 'active'">活跃</button>
        <button :class="{ active: roleFilter === 'silent' }" @click="roleFilter = 'silent'">沉默</button>
      </div>
      <div class="search-box">
        <el-icon><Search /></el-icon>
        <input v-model="keyword" placeholder="按用户名筛选" />
      </div>
    </div>

    <div v-loading="loading" class="table-wrap">
      <table class="admin-table">
        <thead>
          <tr><th>ID</th><th>用户名</th><th>角色</th><th>累计借阅</th><th>当前在借</th><th>最近借阅</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="u in filteredUsers" :key="u.id">
            <td>{{ u.id }}</td>
            <td class="title-cell">{{ u.username }}</td>
            <td>
              <span class="role-chip" :class="{ admin: u.role === 'admin' }">
                {{ u.role === 'admin' ? '管理员' : '读者' }}
              </span>
            </td>
            <td class="heat">{{ userStats(u.id).total }}</td>
            <td><span :class="userStats(u.id).active > 0 ? 'ok' : ''">{{ userStats(u.id).active }}</span></td>
            <td>{{ userStats(u.id).lastBorrow || '—' }}</td>
            <td>
              <span class="status-chip" :class="statusOf(u).type">{{ statusOf(u).label }}</span>
            </td>
            <td>
              <button class="mini-btn" @click="openDetail(u)">详情</button>
              <button class="mini-btn ghost" @click="openReset(u)">重置密码</button>
            </td>
          </tr>
          <tr v-if="!loading && filteredUsers.length === 0">
            <td colspan="8" class="empty-cell">暂无用户数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="createVisible" title="新增用户" width="460px">
      <el-form :model="createForm" label-width="86px">
        <el-form-item label="用户名">
          <el-input v-model="createForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="初始密码">
          <el-input v-model="createForm.password" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="角色">
          <el-radio-group v-model="createForm.role">
            <el-radio-button label="reader">读者</el-radio-button>
            <el-radio-button label="admin">管理员</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="ghost-btn" @click="createVisible = false">取消</button>
        <button class="primary-btn" :disabled="saving" @click="submitCreate">
          {{ saving ? '创建中...' : '创建用户' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置用户密码" width="430px">
      <div class="reset-copy">为用户 <strong>{{ selectedUser?.username }}</strong> 设置新密码。</div>
      <el-input v-model="resetPassword" type="password" show-password placeholder="请输入新密码" />
      <template #footer>
        <button class="ghost-btn" @click="resetVisible = false">取消</button>
        <button class="primary-btn" :disabled="saving" @click="submitReset">
          {{ saving ? '提交中...' : '确认重置' }}
        </button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="用户画像" size="420px">
      <template v-if="selectedUser">
        <div class="profile-card">
          <div class="avatar">{{ selectedUser.username?.charAt(0)?.toUpperCase() }}</div>
          <div>
            <div class="profile-name">{{ selectedUser.username }}</div>
            <div class="profile-sub">UID_{{ selectedUser.id }} · {{ selectedUser.role === 'admin' ? '管理员' : '读者' }}</div>
          </div>
        </div>

        <div class="mini-stat-grid">
          <div><span>{{ userStats(selectedUser.id).total }}</span><label>累计借阅</label></div>
          <div><span>{{ userStats(selectedUser.id).active }}</span><label>当前在借</label></div>
          <div><span>{{ returnedOf(selectedUser.id) }}</span><label>已归还</label></div>
        </div>

        <div class="drawer-section-title">最近借阅流水</div>
        <div class="ledger-list">
          <div v-for="rec in userRecords(selectedUser.id)" :key="rec.id" class="ledger-row">
            <div>
              <div class="ledger-title">{{ titleOf(rec) }}</div>
              <div class="ledger-sub">借出 {{ fmt(rec.borrowedAt) }}</div>
            </div>
            <span class="status-chip" :class="rec.returnedAt ? 'quiet' : 'active'">
              {{ rec.returnedAt ? '已归还' : '在借' }}
            </span>
          </div>
          <div v-if="userRecords(selectedUser.id).length === 0" class="empty-mini">暂无借阅记录</div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh, Search, Download, Plus } from '@element-plus/icons-vue'
import { getAllUsers, getAllBorrowRecords, getBooks, register, forgotPassword } from '@/api'
import { ElMessage } from 'element-plus'

const users = ref([])
const records = ref([])
const books = ref([])
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const roleFilter = ref('all')
const createVisible = ref(false)
const resetVisible = ref(false)
const detailVisible = ref(false)
const selectedUser = ref(null)
const resetPassword = ref('')
const createForm = ref({ username: '', password: '', role: 'reader' })

const adminCount = computed(() => users.value.filter(u => u.role === 'admin').length)
const readerCount = computed(() => users.value.filter(u => u.role !== 'admin').length)

const filteredUsers = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  return users.value.filter(u => {
    if (roleFilter.value === 'admin' && u.role !== 'admin') return false
    if (roleFilter.value === 'reader' && u.role === 'admin') return false
    if (roleFilter.value === 'active' && userStats(u.id).total === 0) return false
    if (roleFilter.value === 'silent' && userStats(u.id).total > 0) return false
    if (!k) return true
    return (u.username || '').toLowerCase().includes(k)
  })
})

const bookMap = computed(() => Object.fromEntries(books.value.map(b => [b.id, b])))

const userStatsMap = computed(() => {
  const map = {}
  for (const rec of records.value) {
    const key = rec.userId
    if (!map[key]) map[key] = { total: 0, active: 0, lastBorrow: '' }
    map[key].total += 1
    if (!rec.returnedAt) map[key].active += 1
    const date = fmt(rec.borrowedAt)
    if (date && date > map[key].lastBorrow) map[key].lastBorrow = date
  }
  return map
})
const userStats = (id) => userStatsMap.value[id] || { total: 0, active: 0, lastBorrow: '' }
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 10) : '')
const returnedOf = (id) => records.value.filter(r => r.userId === id && r.returnedAt).length
const userRecords = (id) => records.value
  .filter(r => r.userId === id)
  .sort((a, b) => String(b.borrowedAt).localeCompare(String(a.borrowedAt)))
  .slice(0, 8)
const titleOf = (rec) => bookMap.value[rec.bookId]?.title || `图书 #${rec.bookId}`
const statusOf = (user) => {
  if (user.role === 'admin') return { label: '系统账号', type: 'admin' }
  const stats = userStats(user.id)
  if (stats.active > 0) return { label: '在借活跃', type: 'active' }
  if (stats.total > 0) return { label: '历史读者', type: 'normal' }
  return { label: '沉默用户', type: 'quiet' }
}

const load = async () => {
  loading.value = true
  try {
    const [userRes, recordRes, bookRes] = await Promise.all([
      getAllUsers(),
      getAllBorrowRecords().catch(() => ({ data: [] })),
      getBooks().catch(() => ({ data: [] }))
    ])
    users.value = userRes.data || []
    records.value = recordRes.data || []
    books.value = bookRes.data || []
  } catch (e) {
    ElMessage.error('加载用户失败：' + (e.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  createForm.value = { username: '', password: '', role: 'reader' }
  createVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.value.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (createForm.value.password.length < 6) {
    ElMessage.warning('初始密码至少 6 位')
    return
  }
  saving.value = true
  try {
    await register(createForm.value.username, createForm.value.password, createForm.value.role)
    ElMessage.success('用户已创建')
    createVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error('创建失败：' + (e.response?.data?.message || e.message))
  } finally {
    saving.value = false
  }
}

const openReset = (user) => {
  selectedUser.value = user
  resetPassword.value = ''
  resetVisible.value = true
}

const submitReset = async () => {
  if (!resetPassword.value || resetPassword.value.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  saving.value = true
  try {
    await forgotPassword(selectedUser.value.username, resetPassword.value)
    ElMessage.success('密码已重置')
    resetVisible.value = false
  } catch (e) {
    ElMessage.error('重置失败：' + (e.response?.data?.message || e.message))
  } finally {
    saving.value = false
  }
}

const openDetail = (user) => {
  selectedUser.value = user
  detailVisible.value = true
}

const exportUsers = () => {
  const rows = [
    ['ID', '用户名', '角色', '累计借阅', '当前在借', '最近借阅'],
    ...filteredUsers.value.map(u => [
      u.id,
      u.username,
      u.role === 'admin' ? '管理员' : '读者',
      userStats(u.id).total,
      userStats(u.id).active,
      userStats(u.id).lastBorrow || ''
    ])
  ]
  const csv = rows.map(row => row.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n')
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'users_export.csv'
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(load)
</script>

<style scoped>
.admin-users { padding: 28px 36px; }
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
.stat-value.purple { color: var(--neon-purple); }

.toolbar { display: flex; gap: 12px; margin-bottom: 20px; align-items: center; }
.primary-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border: none; border-radius: 8px;
  background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue));
  color: #fff; font-weight: 700; cursor: pointer; transition: all 0.2s;
}
.primary-btn:hover:not(:disabled) { box-shadow: 0 0 14px rgba(177,74,237,0.6); }
.primary-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.ghost-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border: 1px solid var(--border-line); border-radius: 8px;
  background: var(--bg-card); color: var(--text-secondary); cursor: pointer; transition: all 0.2s;
}
.ghost-btn:hover { border-color: var(--neon-purple); color: var(--neon-purple); }
.filter-tabs { display: flex; gap: 8px; }
.filter-tabs button {
  padding: 8px 14px;
  border: 1px solid var(--border-line);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-secondary);
  cursor: pointer;
}
.filter-tabs button.active {
  color: var(--neon-purple);
  border-color: var(--neon-purple);
  box-shadow: 0 0 10px rgba(177,74,237,0.35);
}
.search-box {
  margin-left: auto;
  display: flex; align-items: center; gap: 8px;
  padding: 8px 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 20px;
  color: var(--text-muted);
}
.search-box input {
  background: transparent; border: none; outline: none;
  color: var(--text-primary); font-size: 14px; width: 220px;
}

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
.heat { color: var(--neon-cyan); font-weight: 700; }
.ok { color: var(--neon-green); font-weight: 700; }
.role-chip {
  font-size: 12px; padding: 3px 10px; border-radius: 6px;
  background: rgba(141,162,192,0.15); color: var(--text-secondary);
}
.role-chip.admin {
  background: rgba(177,74,237,0.18);
  color: var(--neon-purple);
  border: 1px solid var(--neon-purple);
}
.status-chip {
  font-size: 12px; padding: 3px 10px; border-radius: 6px;
  background: rgba(141,162,192,0.15); color: var(--text-secondary);
}
.status-chip.active { color: var(--neon-cyan); background: rgba(45,226,230,0.12); }
.status-chip.admin { color: var(--neon-purple); background: rgba(177,74,237,0.18); }
.status-chip.normal { color: var(--neon-green); background: rgba(46,230,160,0.12); }
.status-chip.quiet { color: var(--text-muted); background: rgba(90,107,133,0.12); }
.mini-btn {
  padding: 5px 12px; margin-right: 8px;
  border: none; border-radius: 6px;
  background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue));
  color: #fff; font-size: 13px; cursor: pointer; transition: all 0.2s;
}
.mini-btn.ghost {
  background: var(--bg-elevated); color: var(--text-secondary);
  border: 1px solid var(--border-line);
}
.empty-cell { text-align: center; color: var(--text-muted); padding: 40px; }
.reset-copy { color: var(--text-secondary); margin-bottom: 14px; }
.profile-card {
  display: flex; align-items: center; gap: 14px;
  padding: 16px; border: 1px solid var(--border-line);
  border-radius: 12px; background: var(--bg-elevated); margin-bottom: 18px;
}
.avatar {
  width: 52px; height: 52px; border-radius: 12px;
  display: grid; place-items: center;
  background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue));
  color: #fff; font-weight: 800; font-size: 22px;
}
.profile-name { color: var(--text-primary); font-weight: 800; font-size: 18px; }
.profile-sub { color: var(--text-secondary); font-size: 12px; margin-top: 5px; }
.mini-stat-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-bottom: 20px; }
.mini-stat-grid div { background: var(--bg-card); border: 1px solid var(--border-line); border-radius: 10px; padding: 14px; }
.mini-stat-grid span { display: block; color: var(--neon-cyan); font-size: 24px; font-weight: 800; }
.mini-stat-grid label { color: var(--text-secondary); font-size: 12px; }
.drawer-section-title {
  font-size: 15px; font-weight: 700; color: var(--neon-purple);
  padding-left: 10px; border-left: 3px solid var(--neon-purple); margin-bottom: 12px;
}
.ledger-list { display: flex; flex-direction: column; gap: 10px; }
.ledger-row {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 12px; border-radius: 10px; background: var(--bg-elevated);
  border: 1px solid var(--border-line);
}
.ledger-title { color: var(--text-primary); font-weight: 700; }
.ledger-sub { color: var(--text-secondary); font-size: 12px; margin-top: 4px; }
.empty-mini { color: var(--text-muted); text-align: center; padding: 24px 0; }
</style>
