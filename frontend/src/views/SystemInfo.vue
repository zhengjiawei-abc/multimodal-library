<template>
  <div class="system-info-page">
    <div class="page-header">
      <h1><el-icon><Document /></el-icon> 系统架构与说明</h1>
      <p>多模态智能图书馆技术架构与实现细节</p>
    </div>

    <el-card class="intro-card">
      <template #header>
        <span>项目概述</span>
      </template>
      <p>
        这是一个面向<strong>简历项目展示</strong>的 AI 应用开发项目，整合了多种前沿技术，
        展示了从传统 Web 开发到现代 AI 应用的全栈能力。
      </p>
    </el-card>

    <el-tabs v-model="activeTab" type="border-card">
      <!-- 核心功能 -->
      <el-tab-pane label="核心功能" name="features">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#409EFF"><ChatLineSquare /></el-icon>
                  <span>1. 自然语言检索 (LangChain)</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>用户用自然语言描述需求</li>
                <li>系统通过语义分析匹配图书</li>
                <li>支持模糊搜索和智能排序</li>
                <li>基于 LangChain 框架实现</li>
              </ul>
              <el-divider />
              <el-tag type="info">技术亮点：语义理解 + 向量检索</el-tag>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#67C23A"><PictureFilled /></el-icon>
                  <span>2. 封面识别归还 (GPT-4o Vision)</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>上传图书封面照片</li>
                <li>AI 自动识别书名和作者</li>
                <li>智能匹配馆藏并完成归还</li>
                <li><strong>多模态 AI 的典型应用场景</strong></li>
              </ul>
              <el-divider />
              <el-tag type="success">技术亮点：视觉识别 + 文本匹配</el-tag>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#E6A23C"><TrophyBase /></el-icon>
                  <span>3. 智能推荐系统</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>基于用户借阅历史</li>
                <li>协同过滤算法</li>
                <li>个性化推荐</li>
                <li>实时更新推荐结果</li>
              </ul>
              <el-divider />
              <el-tag type="warning">技术亮点：协同过滤 + 用户画像</el-tag>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#F56C6C"><Lightning /></el-icon>
                  <span>4. Redis 缓存优化</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>热门图书 Top10 缓存</li>
                <li>降低数据库查询压力</li>
                <li>提升响应速度</li>
                <li>TTL 2小时自动刷新</li>
              </ul>
              <el-divider />
              <el-tag type="danger">技术亮点：缓存策略 + 性能优化</el-tag>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#409EFF"><MagicStick /></el-icon>
                  <span>5. 多模态智能体 Agent</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>对话式入口，支持文字 + 封面图输入</li>
                <li>意图路由：找书 / 问答 / 关系推荐 / 拍照识别</li>
                <li>工具编排调用检索、RAG、图谱、视觉能力</li>
                <li>回答附图书卡片与知识图谱关系子图</li>
              </ul>
              <el-divider />
              <el-tag type="primary">技术亮点：多模态输入 + 工具编排</el-tag>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="hover">
              <template #header>
                <div class="module-header">
                  <el-icon color="#67C23A"><Share /></el-icon>
                  <span>6. 关系型知识图谱 + 图谱增强 RAG</span>
                </div>
              </template>
              <ul class="feature-list">
                <li>图书/作者/分类/主题为节点，关系表存储图谱</li>
                <li>WROTE / BELONGS_TO / SIMILAR_TO / CO_BORROWED 等关系</li>
                <li>检索后沿图谱多跳扩展上下文，再做 RAG 生成</li>
                <li>ECharts 力导向图可视化，支持多跳关系推荐</li>
              </ul>
              <el-divider />
              <el-tag type="success">技术亮点：知识图谱 + GraphRAG</el-tag>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>

      <!-- 技术架构 -->
      <el-tab-pane label="技术架构" name="architecture">
        <el-card>
          <template #header>
            <span>分层架构设计</span>
          </template>
          <pre class="architecture-diagram">
┌─────────────────────────────────────┐
│         FastAPI Routes              │  ← HTTP 接口层
├─────────────────────────────────────┤
│         Service Layer               │  ← 业务逻辑层
│  - AuthService                      │
│  - BookService                      │
│  - BorrowService                    │
│  - SearchService (LangChain)        │
│  - VisionService (GPT-4o Vision)    │
│  - CacheService (Redis)             │
├─────────────────────────────────────┤
│       Repository Layer              │  ← 数据访问层
│  - BookRepository                   │
│  - UserRepository                   │
│  - BorrowRepository                 │
├─────────────────────────────────────┤
│      SQLAlchemy Models              │  ← ORM 模型层
│  - Book                             │
│  - User                             │
│  - BorrowRecord                     │
├─────────────────────────────────────┤
│         Database                    │  ← 持久化层
│  SQLite / Redis                     │
└─────────────────────────────────────┘
          </pre>
        </el-card>

        <el-card style="margin-top: 20px;">
          <template #header>
            <span>技术特点</span>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <h4>架构设计</h4>
              <ul class="tech-points">
                <li><strong>分层解耦</strong>：路由、业务、数据访问三层分离</li>
                <li><strong>依赖注入</strong>：FastAPI Depends 管理数据库会话</li>
                <li><strong>缓存策略</strong>：Redis 缓存热门数据，TTL 2小时</li>
                <li><strong>错误处理</strong>：统一异常处理与HTTP状态码映射</li>
              </ul>
            </el-col>
            <el-col :span="12">
              <h4>工程实践</h4>
              <ul class="tech-points">
                <li><strong>数据验证</strong>：Pydantic 模型校验请求/响应</li>
                <li><strong>API 文档</strong>：自动生成 Swagger UI 文档</li>
                <li><strong>环境配置</strong>：.env 文件管理敏感信息</li>
                <li><strong>测试覆盖</strong>：单元测试与集成测试</li>
              </ul>
            </el-col>
          </el-row>
        </el-card>
      </el-tab-pane>

      <!-- 技术栈 -->
      <el-tab-pane label="技术栈" name="tech-stack">
        <el-table :data="techStack" stripe border>
          <el-table-column prop="category" label="分类" width="150">
            <template #default="scope">
              <el-tag :type="getCategoryType(scope.row.category)">{{ scope.row.category }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="tech" label="技术" width="200" />
          <el-table-column prop="usage" label="用途" />
          <el-table-column prop="version" label="版本" width="120" />
        </el-table>
      </el-tab-pane>

      <!-- 简历亮点 -->
      <el-tab-pane label="简历亮点" name="highlights">
        <el-timeline>
          <el-timeline-item
            v-for="(item, index) in highlights"
            :key="index"
            :icon="item.icon"
            :type="item.type"
            :size="item.size"
            timestamp=""
          >
            <el-card>
              <h3>{{ item.title }}</h3>
              <p>{{ item.description }}</p>
              <el-tag v-for="tag in item.tags" :key="tag" :type="item.type" class="highlight-tag">
                {{ tag }}
              </el-tag>
            </el-card>
          </el-timeline-item>
        </el-timeline>
      </el-tab-pane>

      <!-- 多模态演示 -->
      <el-tab-pane label="多模态AI" name="multimodal">
        <el-alert
          title="多模态AI核心价值"
          type="success"
          :closable="false"
          style="margin-bottom: 20px;"
        >
          本系统的核心亮点是<strong>多模态AI应用</strong>：处理文本和图像两种不同类型的输入数据，
          展示了现代AI应用的跨模态能力。
        </el-alert>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-card shadow="hover" class="modal-card">
              <div class="modal-icon">
                <el-icon :size="60" color="#409EFF"><ChatLineSquare /></el-icon>
              </div>
              <h3>文本模态</h3>
              <p>自然语言理解与语义检索</p>
              <ul class="modal-features">
                <li>NLP 技术</li>
                <li>语义向量化</li>
                <li>相似度计算</li>
              </ul>
            </el-card>
          </el-col>

          <el-col :span="8">
            <el-card shadow="hover" class="modal-card">
              <div class="modal-icon">
                <el-icon :size="60" color="#67C23A"><PictureFilled /></el-icon>
              </div>
              <h3>视觉模态</h3>
              <p>图像识别与文字提取</p>
              <ul class="modal-features">
                <li>GPT-4o Vision</li>
                <li>OCR 文字识别</li>
                <li>图像理解</li>
              </ul>
            </el-card>
          </el-col>

          <el-col :span="8">
            <el-card shadow="hover" class="modal-card">
              <div class="modal-icon">
                <el-icon :size="60" color="#E6A23C"><Connection /></el-icon>
              </div>
              <h3>跨模态融合</h3>
              <p>不同模态数据的整合匹配</p>
              <ul class="modal-features">
                <li>图文匹配</li>
                <li>模糊搜索</li>
                <li>智能归还</li>
              </ul>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Document, ChatLineSquare, PictureFilled, TrophyBase, Lightning, Connection, MagicStick, Share } from '@element-plus/icons-vue'

const activeTab = ref('features')

const techStack = [
  { category: '后端框架', tech: 'Python 3.12', usage: '后端开发语言', version: '3.12+' },
  { category: '后端框架', tech: 'FastAPI', usage: '高性能 Web 框架', version: '0.115+' },
  { category: '后端框架', tech: 'SQLAlchemy', usage: 'ORM 数据库操作', version: '2.0+' },
  { category: '数据存储', tech: 'SQLite', usage: '轻量级数据库', version: '3.x' },
  { category: '数据存储', tech: 'Redis', usage: '缓存中间件', version: '7.x' },
  { category: 'AI模型', tech: 'GPT-4o Vision', usage: '多模态图像识别', version: 'Latest' },
  { category: 'AI模型', tech: 'LangChain', usage: 'AI 应用开发框架', version: '0.1+' },
  { category: 'AI模型', tech: 'OpenAI API', usage: 'AI 模型接口', version: 'v1' },
  { category: 'AI模型', tech: '知识图谱 (GraphRAG)', usage: '关系型图谱 + 图谱增强检索', version: '-' },
  { category: 'AI模型', tech: '多模态 Agent', usage: '意图路由与工具编排', version: '-' },
  { category: '前端框架', tech: 'Vue 3', usage: '渐进式前端框架', version: '3.4+' },
  { category: '前端框架', tech: 'Element Plus', usage: 'UI 组件库', version: '2.5+' },
  { category: '前端框架', tech: 'ECharts', usage: '知识图谱力导向图可视化', version: '6.x' },
  { category: '前端框架', tech: 'Vite', usage: '前端构建工具', version: '5.0+' },
  { category: '认证', tech: 'JWT', usage: '身份认证与授权', version: '-' }
]

const highlights = [
  {
    title: '后端架构能力',
    description: '基于 FastAPI 构建 RESTful API，采用 Router/Service/Repository 三层架构设计，实现高内聚低耦合',
    tags: ['分层架构', 'RESTful API', '依赖注入'],
    type: 'primary',
    size: 'large',
    icon: 'Grid'
  },
  {
    title: 'AI 工程能力',
    description: '集成 GPT-4o Vision 和 LangChain，展示多模态 AI 应用开发经验，实现文本和图像的跨模态处理',
    tags: ['GPT-4o Vision', 'LangChain', '多模态AI'],
    type: 'success',
    size: 'large',
    icon: 'Star'
  },
  {
    title: '性能优化能力',
    description: '使用 Redis 缓存热门数据，降低数据库查询压力，提升系统响应速度和用户体验',
    tags: ['Redis缓存', '性能优化', '高并发'],
    type: 'warning',
    size: 'large',
    icon: 'Lightning'
  },
  {
    title: '全栈开发能力',
    description: '独立完成后端 API、Vue3 前端界面、Gradio 演示页的开发，展示全栈开发能力',
    tags: ['FastAPI', 'Vue3', '全栈开发'],
    type: 'danger',
    size: 'large',
    icon: 'Compass'
  },
  {
    title: '工程实践能力',
    description: '完整的项目结构、环境配置管理、API 文档、测试覆盖，展示规范的工程实践',
    tags: ['项目管理', '文档规范', '测试'],
    type: 'info',
    size: 'large',
    icon: 'Files'
  }
]

const getCategoryType = (category) => {
  const types = {
    '后端框架': 'primary',
    '数据存储': 'success',
    'AI模型': 'warning',
    '前端框架': 'danger',
    '认证': 'info'
  }
  return types[category] || ''
}
</script>

<style scoped>
.system-info-page {
  padding: 30px;
}

.page-header {
  text-align: center;
  margin-bottom: 30px;
}

.page-header h1 {
  font-size: 32px;
  color: var(--text-primary);
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.page-header p {
  font-size: 16px;
  color: var(--text-secondary);
}

.intro-card {
  margin-bottom: 20px;
}

.intro-card p {
  font-size: 16px;
  line-height: 1.8;
  color: var(--text-secondary);
}

.module-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 15px 0;
}

.feature-list li {
  padding: 8px 0;
  color: var(--text-secondary);
  line-height: 1.6;
}

.feature-list li::before {
  content: "✓ ";
  color: var(--neon-green);
  font-weight: bold;
  margin-right: 8px;
}

.architecture-diagram {
  background: var(--bg-elevated);
  color: var(--text-primary);
  padding: 20px;
  border-radius: 8px;
  font-family: 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  overflow-x: auto;
}

.tech-points {
  list-style: none;
  padding: 0;
  margin: 15px 0;
}

.tech-points li {
  padding: 8px 0;
  color: var(--text-secondary);
  line-height: 1.8;
}

.highlight-tag {
  margin-right: 8px;
  margin-top: 8px;
}

.modal-card {
  text-align: center;
  padding: 20px;
}

.modal-icon {
  margin-bottom: 20px;
}

.modal-card h3 {
  margin: 15px 0;
  color: var(--text-primary);
}

.modal-card p {
  color: var(--text-secondary);
  margin-bottom: 15px;
}

.modal-features {
  list-style: none;
  padding: 0;
  margin: 0;
}

.modal-features li {
  padding: 5px 0;
  color: var(--text-muted);
  font-size: 14px;
}
</style>
