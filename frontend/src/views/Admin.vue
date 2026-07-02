<template>
  <div class="admin-page">
    <div class="page-head">
      <h1 class="neon-title page-title">管理员控制台</h1>
      <div class="mono-label">ADMIN_CONSOLE :: LIBRARY_OPS</div>
      <div class="title-underline"></div>
    </div>

    <!-- 权限拦截 -->
    <div v-if="!auth.isAdmin.value" class="no-access">
      <el-icon :size="48"><Lock /></el-icon>
      <p>需要管理员权限才能访问此页面</p>
      <button class="primary-btn" @click="$router.push('/login')">前往登录</button>
    </div>

    <template v-else>
      <!-- 统计卡片 -->
      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-label">馆藏图书</div>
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
          <div class="stat-label">累计借阅</div>
          <div class="stat-value cyan">{{ totalBorrowCount }}</div>
        </div>
      </div>

      <!-- 工具栏 -->
      <div class="toolbar">
        <button class="primary-btn" @click="openCreate">
          <el-icon><Plus /></el-icon> 新增图书
        </button>
        <button class="ghost-btn" @click="loadBooks">
          <el-icon><Refresh /></el-icon> 刷新
        </button>
      </div>

      <!-- 图书管理表 -->
      <div v-loading="loading" class="table-wrap">
        <table class="admin-table">
          <thead>
            <tr>
              <th>ID</th><th>书名</th><th>作者</th><th>分类</th>
              <th>可借/总量</th><th>热度</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="b in books" :key="b.id">
              <td>{{ b.id }}</td>
              <td class="title-cell">{{ b.title }}</td>
              <td>{{ b.author }}</td>
              <td><span class="cat-tag">{{ b.category }}</span></td>
              <td>
                <span :class="b.availableCopies > 0 ? 'ok' : 'no'">{{ b.availableCopies }}</span>
                / {{ b.totalCopies }}
              </td>
              <td class="heat">{{ b.borrowCount ?? 0 }}</td>
              <td>
                <button class="mini-btn" @click="openEdit(b)">编辑</button>
                <button class="mini-btn ghost" @click="adjustStock(b)">调库存</button>
              </td>
            </tr>
            <tr v-if="!loading && books.length === 0">
              <td colspan="7" class="empty-cell">暂无图书数据</td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑图书' : '新增图书'" width="520px">
      <el-form :model="formData" label-width="90px">
        <el-form-item label="ISBN">
          <el-input v-model="formData.isbn" :disabled="!!editingId" placeholder="978-..." />
        </el-form-item>
        <el-form-item label="书名">
          <el-input v-model="formData.title" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="formData.author" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="formData.category" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="formData.summary" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="总副本">
          <el-input-number v-model="formData.totalCopies" :min="1" :max="999" />
        </el-form-item>
        <el-form-item label="可借副本" v-if="editingId">
          <el-input-number v-model="formData.availableCopies" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="ghost-btn" @click="dialogVisible = false">取消</button>
        <button class="primary-btn" @click="submitForm" :disabled="saving">
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Plus, Refresh, Lock } from '@element-plus/icons-vue'
import { getBooks, createBook, updateBook } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import auth from '@/store/auth'

const books = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)

const formData = ref({
  isbn: '', title: '', author: '', category: '', summary: '',
  totalCopies: 1, availableCopies: 1
})

const totalCopies = computed(() => books.value.reduce((s, b) => s + (b.totalCopies ?? 0), 0))
const totalAvailable = computed(() => books.value.reduce((s, b) => s + (b.availableCopies ?? 0), 0))
const activeBorrows = computed(() => totalCopies.value - totalAvailable.value)
const totalBorrowCount = computed(() => books.value.reduce((s, b) => s + (b.borrowCount ?? 0), 0))

const loadBooks = async () => {
  loading.value = true
  try {
    const { data } = await getBooks()
    books.value = data || []
  } catch (e) {
    ElMessage.error('加载图书失败')
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  editingId.value = null
  formData.value = { isbn: '', title: '', author: '', category: '', summary: '', totalCopies: 1, availableCopies: 1 }
  dialogVisible.value = true
}

const openEdit = (b) => {
  editingId.value = b.id
  formData.value = { ...b }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!formData.value.title) {
    ElMessage.warning('书名不能为空')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateBook(editingId.value, formData.value)
      ElMessage.success('图书已更新')
    } else {
      const payload = { ...formData.value, availableCopies: formData.value.totalCopies }
      await createBook(payload)
      ElMessage.success('图书已新增')
    }
    dialogVisible.value = false
    loadBooks()
  } catch (e) {
    ElMessage.error('保存失败：' + (e.response?.data?.message || e.message))
  } finally {
    saving.value = false
  }
}

const adjustStock = async (b) => {
  try {
    const { value } = await ElMessageBox.prompt(
      `调整《${b.title}》的总副本数（当前 ${b.totalCopies}）`,
      '库存调整',
      { inputValue: String(b.totalCopies), inputPattern: /^\d+$/, inputErrorMessage: '请输入数字' }
    )
    const newTotal = parseInt(value, 10)
    const delta = newTotal - b.totalCopies
    await updateBook(b.id, {
      totalCopies: newTotal,
      availableCopies: Math.max(0, (b.availableCopies ?? 0) + delta)
    })
    ElMessage.success('库存已调整')
    loadBooks()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('调整失败')
  }
}

onMounted(() => {
  if (auth.isAdmin.value) loadBooks()
})
</script>

<style scoped>
.admin-page { padding: 28px 36px; }
.page-head { margin-bottom: 28px; }
.page-title { font-size: 40px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-cyan), transparent);
}

.no-access {
  text-align: center;
  padding: 80px;
  color: var(--text-muted);
}
.no-access p { margin: 16px 0 24px; }

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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

.toolbar { display: flex; gap: 12px; margin-bottom: 20px; }
.primary-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border: none; border-radius: 8px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f; font-weight: 700; cursor: pointer; transition: all 0.2s;
}
.primary-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.primary-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.ghost-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border: 1px solid var(--border-line); border-radius: 8px;
  background: var(--bg-card); color: var(--text-secondary); cursor: pointer; transition: all 0.2s;
}
.ghost-btn:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }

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
.cat-tag {
  font-size: 12px; padding: 3px 10px;
  background: rgba(45,226,230,0.12); border: 1px solid var(--border-line);
  border-radius: 6px; color: var(--neon-cyan);
}
.ok { color: var(--neon-green); font-weight: 700; }
.no { color: var(--text-muted); font-weight: 700; }
.heat { color: var(--neon-cyan); font-weight: 700; }
.mini-btn {
  padding: 5px 12px; margin-right: 8px;
  border: none; border-radius: 6px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f; font-size: 13px; cursor: pointer; transition: all 0.2s;
}
.mini-btn.ghost {
  background: var(--bg-elevated); color: var(--text-secondary);
  border: 1px solid var(--border-line);
}
.mini-btn:hover { opacity: 0.85; }
.empty-cell { text-align: center; color: var(--text-muted); padding: 40px; }
</style>
