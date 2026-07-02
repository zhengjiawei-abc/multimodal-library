<template>
  <div class="nlp-search-page">
    <div class="page-header">
      <h1 class="neon-title"><el-icon><Search /></el-icon> 自然语言图书检索</h1>
      <p class="mono-label">SEMANTIC_SEARCH_ENGINE :: LANGCHAIN_NLP</p>
    </div>

    <el-card class="search-card">
      <el-row :gutter="20">
        <el-col :span="16">
          <el-input
            v-model="searchQuery"
            placeholder="例如：我想看关于江南文化的小说、推荐人工智能入门书籍..."
            size="large"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prepend>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>

          <div class="examples">
            <span>试试这些：</span>
            <el-tag
              v-for="example in examples"
              :key="example"
              @click="searchQuery = example; handleSearch()"
              class="example-tag"
            >
              {{ example }}
            </el-tag>
          </div>
        </el-col>

        <el-col :span="8">
          <el-card shadow="never" class="tips-card">
            <h4>检索特点</h4>
            <ul>
              <li>语义理解：理解自然语言意图</li>
              <li>智能匹配：基于内容相似度</li>
              <li>快速响应：毫秒级检索速度</li>
              <li>自动排序：按相关性排序</li>
            </ul>
          </el-card>
        </el-col>
      </el-row>

      <el-button type="primary" size="large" @click="handleSearch" :loading="searching" class="search-btn">
        <el-icon><Search /></el-icon>
        开始检索
      </el-button>
    </el-card>

    <!-- 检索结果 -->
    <el-card v-if="searchResults.length > 0 || searched" class="results-card">
      <template #header>
        <div class="results-header">
          <span>检索结果</span>
          <el-tag v-if="searchResults.length > 0" type="success">
            找到 {{ searchResults.length }} 本相关图书
          </el-tag>
          <el-tag v-else type="info">未找到相关图书</el-tag>
        </div>
      </template>

      <el-table :data="searchResults" stripe v-loading="searching">
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="title" label="书名" min-width="200">
          <template #default="scope">
            <strong>{{ scope.row.title }}</strong>
          </template>
        </el-table-column>
        <el-table-column prop="author" label="作者" width="150" />
        <el-table-column prop="category" label="分类" width="120">
          <template #default="scope">
            <el-tag>{{ scope.row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="相关度" width="120" sortable>
          <template #default="scope">
            <el-progress
              :percentage="Math.round(scope.row.score * 100)"
              :color="getScoreColor(scope.row.score)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="summary" label="摘要" min-width="300" show-overflow-tooltip />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { searchBooks } from '@/api'
import { ElMessage } from 'element-plus'

const route = useRoute()
const searchQuery = ref('我想看江南文化的小说')
const searchResults = ref([])
const searching = ref(false)
const searched = ref(false)

const examples = [
  '我想看江南文化的小说',
  '推荐人工智能入门书籍',
  '有哪些经典文学作品',
  '数据结构相关的教材'
]

const handleSearch = async () => {
  if (!searchQuery.value.trim()) {
    ElMessage.warning('请输入检索内容')
    return
  }

  searching.value = true
  searched.value = true

  try {
    const { data } = await searchBooks(searchQuery.value)
    searchResults.value = data
    if (data.length > 0) {
      ElMessage.success(`找到 ${data.length} 本相关图书`)
    } else {
      ElMessage.info('未找到相关图书，请尝试其他关键词')
    }
  } catch (error) {
    ElMessage.error('检索失败：' + error.message)
    searchResults.value = []
  } finally {
    searching.value = false
  }
}

const getScoreColor = (score) => {
  if (score >= 0.8) return '#67C23A'
  if (score >= 0.6) return '#E6A23C'
  return '#F56C6C'
}

onMounted(() => {
  if (route.query.q) {
    searchQuery.value = route.query.q
    handleSearch()
  }
})
</script>

<style scoped>
.nlp-search-page {
  padding: 30px;
}

.page-header {
  text-align: center;
  margin-bottom: 30px;
}

.page-header h1 {
  font-size: 32px;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.page-header p {
  font-size: 16px;
}

.search-card {
  margin-bottom: 20px;
}

.examples {
  margin-top: 15px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.examples span {
  color: var(--text-secondary);
  font-size: 14px;
}

.example-tag {
  cursor: pointer;
  transition: all 0.3s;
}

.example-tag:hover {
  transform: scale(1.05);
}

.tips-card {
  background: var(--bg-elevated) !important;
}

.tips-card h4 {
  margin-bottom: 10px;
  color: var(--neon-cyan);
}

.tips-card ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.tips-card li {
  padding: 5px 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.search-btn {
  width: 100%;
  margin-top: 20px;
}

.results-card {
  animation: fadeIn 0.5s;
}

.results-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>
