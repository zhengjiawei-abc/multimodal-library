<template>
  <div class="admin-books">
    <div class="page-head">
      <h1 class="neon-title page-title">图书管理</h1>
      <div class="mono-label">BOOK_MANAGEMENT :: CATALOG_OPS</div>
      <div class="title-underline"></div>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <button class="primary-btn" @click="openCreate">
        <el-icon><Plus /></el-icon> 新增图书
      </button>
      <button class="ghost-btn" @click="loadBooks">
        <el-icon><Refresh /></el-icon> 刷新
      </button>
      <button class="ghost-btn" @click="exportBooks">
        <el-icon><Download /></el-icon> 导出
      </button>
      <div class="filter-tabs">
        <button :class="{ active: stockFilter === 'all' }" @click="stockFilter = 'all'">全部</button>
        <button :class="{ active: stockFilter === 'low' }" @click="stockFilter = 'low'">低库存</button>
        <button :class="{ active: stockFilter === 'empty' }" @click="stockFilter = 'empty'">缺货</button>
      </div>
      <div class="search-box">
        <el-icon><Search /></el-icon>
        <input v-model="keyword" placeholder="按书名 / 作者 / 分类筛选" />
      </div>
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
          <tr v-for="b in filteredBooks" :key="b.id">
            <td>{{ b.id }}</td>
            <td class="title-cell">{{ b.title }}</td>
            <td>{{ b.author }}</td>
            <td><span class="cat-tag">{{ b.category }}</span></td>
            <td>
              <span :class="b.availableCopies > 0 ? 'ok' : 'no'">{{ b.availableCopies }}</span>
              / {{ b.totalCopies }}
              <span v-if="isLowStock(b)" class="warn-chip">预警</span>
            </td>
            <td class="heat">{{ b.borrowCount ?? 0 }}</td>
            <td>
              <button class="mini-btn" @click="openEdit(b)">编辑</button>
              <button class="mini-btn ghost" @click="adjustStock(b)">调库存</button>
              <button class="mini-btn danger" @click="removeBook(b)">删除</button>
            </td>
          </tr>
          <tr v-if="!loading && filteredBooks.length === 0">
            <td colspan="7" class="empty-cell">暂无图书数据</td>
          </tr>
        </tbody>
      </table>
    </div>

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
        <el-form-item label="封面">
          <div class="cover-upload">
            <div class="cover-preview">
              <img v-if="formData.coverUrl" :src="formData.coverUrl" alt="封面" />
              <span v-else class="cover-placeholder">无封面</span>
            </div>
            <div class="cover-actions">
              <input
                ref="coverInput"
                type="file"
                accept="image/png,image/jpeg,image/gif,image/webp"
                style="display:none"
                @change="onCoverPicked"
              />
              <button type="button" class="mini-btn ghost" :disabled="uploading" @click="coverInput?.click()">
                {{ uploading ? '上传中...' : '上传图片' }}
              </button>
              <button
                v-if="formData.coverUrl"
                type="button"
                class="mini-btn danger"
                @click="formData.coverUrl = ''"
              >移除</button>
              <el-input v-model="formData.coverUrl" placeholder="或直接填写封面 URL" />
            </div>
          </div>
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
import { Plus, Refresh, Search, Download } from '@element-plus/icons-vue'
import { getBooks, createBook, updateBook, deleteBook, uploadCover } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const books = ref([])
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const keyword = ref('')
const stockFilter = ref('all')
const coverInput = ref(null)

const formData = ref({
  isbn: '', title: '', author: '', category: '', coverUrl: '', summary: '',
  totalCopies: 1, availableCopies: 1
})

const filteredBooks = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  return books.value.filter(b => {
    if (stockFilter.value === 'low' && !isLowStock(b)) return false
    if (stockFilter.value === 'empty' && (b.availableCopies ?? 0) > 0) return false
    if (!k) return true
    return [b.title, b.author, b.category].some(v => (v || '').toLowerCase().includes(k))
  })
})

const isLowStock = (b) =>
  (b.totalCopies ?? 0) > 0 && (b.availableCopies ?? 0) <= Math.max(1, Math.floor((b.totalCopies ?? 0) * 0.2))

const exportBooks = () => {
  const rows = [
    ['ID', 'ISBN', '书名', '作者', '分类', '可借副本', '总副本', '借阅热度'],
    ...filteredBooks.value.map(b => [
      b.id, b.isbn, b.title, b.author, b.category, b.availableCopies ?? 0, b.totalCopies ?? 0, b.borrowCount ?? 0
    ])
  ]
  downloadCsv('books_export.csv', rows)
}

const downloadCsv = (filename, rows) => {
  const csv = rows.map(row =>
    row.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')
  ).join('\n')
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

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
  formData.value = { isbn: '', title: '', author: '', category: '', coverUrl: '', summary: '', totalCopies: 1, availableCopies: 1 }
  dialogVisible.value = true
}

const openEdit = (b) => {
  editingId.value = b.id
  formData.value = { ...b }
  dialogVisible.value = true
}

const onCoverPicked = async (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 10MB')
    e.target.value = ''
    return
  }
  uploading.value = true
  try {
    const { data } = await uploadCover(file)
    formData.value.coverUrl = data.url
    ElMessage.success('封面已上传')
  } catch (err) {
    ElMessage.error('上传失败：' + (err.response?.data?.message || err.message))
  } finally {
    uploading.value = false
    e.target.value = ''
  }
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

const removeBook = async (b) => {
  try {
    await ElMessageBox.confirm(
      `确认删除《${b.title}》？该操作不可恢复。`,
      '删除图书',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteBook(b.id)
    ElMessage.success('图书已删除')
    loadBooks()
  } catch (e) {
    if (e === 'cancel') return
    if (e.response?.status === 409) {
      ElMessage.error('该书仍有未归还的借阅记录，无法删除')
    } else {
      ElMessage.error('删除失败：' + (e.response?.data || e.message))
    }
  }
}

onMounted(loadBooks)
</script>

<style scoped>
.admin-books { padding: 28px 36px; }
.page-head { margin-bottom: 24px; }
.page-title { font-size: 36px; font-weight: 800; margin-bottom: 8px; }
.title-underline {
  height: 2px; width: 100%; margin-top: 16px;
  background: linear-gradient(90deg, var(--neon-purple), transparent);
}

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
.search-box {
  margin-left: auto;
  display: flex; align-items: center; gap: 8px;
  padding: 8px 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 20px;
  color: var(--text-muted);
}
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
.cat-tag {
  font-size: 12px; padding: 3px 10px;
  background: rgba(177,74,237,0.12); border: 1px solid var(--border-line);
  border-radius: 6px; color: var(--neon-purple);
}
.ok { color: var(--neon-green); font-weight: 700; }
.no { color: var(--text-muted); font-weight: 700; }
.heat { color: var(--neon-cyan); font-weight: 700; }
.warn-chip {
  margin-left: 8px;
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 6px;
  color: #ffb347;
  background: rgba(255,179,71,0.12);
}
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
.mini-btn.danger {
  background: transparent; color: var(--neon-pink);
  border: 1px solid var(--neon-pink);
}
.mini-btn:hover { opacity: 0.85; }
.empty-cell { text-align: center; color: var(--text-muted); padding: 40px; }

.cover-upload { display: flex; gap: 14px; align-items: flex-start; width: 100%; }
.cover-preview {
  width: 80px; height: 110px; flex-shrink: 0;
  border: 1px solid var(--border-line); border-radius: 8px;
  background: var(--bg-elevated); overflow: hidden;
  display: flex; align-items: center; justify-content: center;
}
.cover-preview img { width: 100%; height: 100%; object-fit: cover; }
.cover-placeholder { font-size: 12px; color: var(--text-muted); }
.cover-actions { display: flex; flex-direction: column; gap: 8px; flex: 1; }
.cover-actions .mini-btn { margin-right: 0; align-self: flex-start; }
</style>
