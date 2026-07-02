<template>
  <div class="graph-page">
    <div class="page-header">
      <h1 class="neon-title"><el-icon><Share /></el-icon> 关系型知识图谱</h1>
      <p class="mono-label">KNOWLEDGE_GRAPH :: BOOK · AUTHOR · CATEGORY · TOPIC</p>
    </div>

    <el-card class="graph-card">
      <div class="toolbar">
        <div class="legend">
          <span class="lg lg-book">图书</span>
          <span class="lg lg-author">作者</span>
          <span class="lg lg-cat">分类</span>
          <span class="lg lg-topic">主题</span>
        </div>
        <div class="stats" v-if="graph.nodes.length">
          {{ graph.nodes.length }} 节点 · {{ graph.links.length }} 关系
        </div>
        <div class="actions">
          <el-button size="small" :loading="loading" @click="load">刷新</el-button>
          <el-button size="small" type="primary" :loading="rebuilding" @click="rebuild">重建图谱</el-button>
        </div>
      </div>

      <el-empty v-if="!loading && !graph.nodes.length" description="图谱为空，点击「重建图谱」从馆藏数据生成" />
      <GraphCanvas
        v-else
        :data="graph"
        :height="560"
        @node-click="onNodeClick"
      />
    </el-card>

    <!-- 节点详情抽屉 -->
    <el-drawer v-model="drawer" :title="activeNode?.name" size="360px" direction="rtl">
      <div v-if="activeNode" class="node-detail">
        <el-tag effect="dark">{{ typeLabel(activeNode.type) }}</el-tag>
        <h3>{{ activeNode.name }}</h3>

        <template v-if="activeNode.bookId">
          <el-button type="primary" plain size="small" @click="goBook(activeNode.bookId)">
            查看图书详情
          </el-button>
          <el-divider>图谱关联推荐</el-divider>
          <div v-if="related.length" class="related-list">
            <div v-for="r in related" :key="r.id" class="related-item" @click="goBook(r.id)">
              <span class="r-title">《{{ r.title }}》</span>
              <span class="r-reason">{{ r.reason }}</span>
            </div>
          </div>
          <el-empty v-else description="暂无关联推荐" :image-size="60" />
        </template>
        <p v-else class="node-tip">这是一个 {{ typeLabel(activeNode.type) }} 节点，点击图中相连的图书可查看详情。</p>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Share } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getKnowledgeGraph, rebuildGraph, getRelatedBooks } from '@/api'
import GraphCanvas from '@/components/GraphCanvas.vue'

const router = useRouter()
const graph = ref({ nodes: [], links: [], categories: [] })
const loading = ref(false)
const rebuilding = ref(false)

const drawer = ref(false)
const activeNode = ref(null)
const related = ref([])

const TYPE_LABEL = { BOOK: '图书', AUTHOR: '作者', CATEGORY: '分类', TOPIC: '主题' }
const typeLabel = (t) => TYPE_LABEL[t] || t

async function load() {
  loading.value = true
  try {
    const { data } = await getKnowledgeGraph()
    graph.value = normalize(data)
  } catch (e) {
    ElMessage.error('加载图谱失败：' + (e.response?.data?.message || e.message))
  } finally {
    loading.value = false
  }
}

function normalize(data) {
  return {
    nodes: data?.nodes || [],
    links: data?.links || [],
    categories: data?.categories || []
  }
}

async function rebuild() {
  rebuilding.value = true
  try {
    const { data } = await rebuildGraph()
    graph.value = normalize(data)
    ElMessage.success('图谱已重建')
  } catch (e) {
    ElMessage.error('重建失败：' + (e.response?.data?.message || e.message))
  } finally {
    rebuilding.value = false
  }
}

async function onNodeClick(node) {
  activeNode.value = node
  related.value = []
  drawer.value = true
  if (node.bookId) {
    try {
      const { data } = await getRelatedBooks(node.bookId, 6)
      // 后端返回 { bookId: reason }，需要回填标题
      const idToTitle = {}
      graph.value.nodes.forEach(n => { if (n.bookId) idToTitle[n.bookId] = n.name })
      related.value = Object.entries(data).map(([id, reason]) => ({
        id: Number(id),
        title: idToTitle[id] || ('#' + id),
        reason
      }))
    } catch (e) {
      /* 静默 */
    }
  }
}

function goBook(id) {
  drawer.value = false
  router.push(`/book/${id}`)
}

onMounted(load)
</script>

<style scoped>
.graph-page { padding: 30px; }
.page-header { text-align: center; margin-bottom: 24px; }
.page-header h1 {
  font-size: 30px; display: flex; align-items: center; justify-content: center; gap: 10px;
}
.mono-label { font-family: 'Courier New', monospace; color: var(--text-muted); font-size: 13px; }

.toolbar {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 12px; flex-wrap: wrap; gap: 12px;
}
.legend { display: flex; gap: 14px; }
.lg { font-size: 13px; display: flex; align-items: center; gap: 6px; color: var(--text-secondary); }
.lg::before { content: ''; width: 12px; height: 12px; border-radius: 50%; }
.lg-book::before { background: #22d3ee; }
.lg-author::before { background: #a78bfa; }
.lg-cat::before { background: #34d399; }
.lg-topic::before { background: #fbbf24; }
.stats { color: var(--text-muted); font-size: 13px; }

.node-detail h3 { margin: 12px 0; color: var(--text-primary); }
.node-tip { color: var(--text-secondary); font-size: 14px; line-height: 1.7; }
.related-list { display: flex; flex-direction: column; gap: 8px; }
.related-item {
  padding: 10px 12px; border: 1px solid var(--border-line); border-radius: 8px;
  cursor: pointer; transition: all 0.2s;
}
.related-item:hover { border-color: var(--neon-cyan); box-shadow: var(--glow-cyan); }
.r-title { font-weight: 600; color: var(--text-primary); display: block; font-size: 14px; }
.r-reason { color: var(--text-muted); font-size: 12px; }
</style>
