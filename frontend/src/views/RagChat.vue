<template>
  <div class="rag-page">
    <div class="page-header">
      <h1 class="neon-title"><el-icon><MagicStick /></el-icon> AI 知识问答</h1>
      <p class="mono-label">RAG_PIPELINE :: RETRIEVAL_AUGMENTED_GENERATION</p>
    </div>

    <el-row :gutter="20">
      <el-col :span="16">
        <el-card class="rag-card">
          <template #header>
            <div class="rag-header">
              <span><el-icon><ChatLineSquare /></el-icon> 向馆藏提问</span>
              <el-tag size="small" type="warning">检索 + 生成</el-tag>
            </div>
          </template>

          <el-input
            v-model="ragQuestion"
            type="textarea"
            :rows="3"
            placeholder="向馆藏提问，例如：有没有适合入门人工智能的书？江南题材的小说推荐一本"
            @keyup.enter.ctrl="handleAsk"
          />

          <div class="examples">
            <span>试试这些：</span>
            <el-tag
              v-for="example in examples"
              :key="example"
              @click="ragQuestion = example; handleAsk()"
              class="example-tag"
            >
              {{ example }}
            </el-tag>
          </div>

          <el-button type="primary" size="large" @click="handleAsk" :loading="asking" class="rag-btn">
            <el-icon><MagicStick /></el-icon>
            AI 问答
          </el-button>

          <!-- 进度：检索命中即刻反馈，思考阶段显示计时，避免空白等待 -->
          <div v-if="thinking || streaming" class="rag-progress">
            <div class="prog-step done">
              <span class="prog-dot"></span>
              检索完成 · 命中 {{ sources.length }} 本馆藏
            </div>
            <div class="prog-step" :class="{ done: streaming }">
              <span class="prog-dot" :class="{ spin: thinking }"></span>
              <template v-if="thinking">{{ thinkingLabel }} {{ elapsed }}s</template>
              <template v-else>正在生成回答…</template>
            </div>
          </div>

          <!-- 回答 -->
          <div v-if="ragResult || answerText || sources.length" class="rag-answer-block">
            <el-alert
              v-if="ragResult && ragResult.mock"
              title="演示模式：未配置大模型 Key，回答由检索结果模板生成"
              type="info"
              :closable="false"
              show-icon
              style="margin-bottom: 12px;"
            />
            <div v-if="answerText || streaming" class="rag-answer">{{ answerText }}<span v-if="streaming" class="cursor">▋</span></div>

            <div v-if="sources.length" class="rag-sources">
              <div class="rag-sources-title">引用来源（{{ sources.length }} 本馆藏）</div>
              <ol>
                <li v-for="(s, i) in sources" :key="i">
                  <strong>{{ s.title }}</strong>
                  <span v-if="s.author"> · {{ s.author }}</span>
                  <el-tag v-if="s.category" size="small" class="rag-source-tag">{{ s.category }}</el-tag>
                </li>
              </ol>
            </div>
          </div>

          <el-empty v-else-if="!asking && !thinking" description="输入问题，AI 会基于馆藏图书作答并标注引用" />
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never" class="tips-card">
          <h4>RAG 工作原理</h4>
          <ol class="rag-steps">
            <li><strong>检索</strong>：从馆藏中召回与问题最相关的图书</li>
            <li><strong>增强</strong>：把命中图书作为上下文注入提示词</li>
            <li><strong>生成</strong>：LLM 依据上下文作答并标注引用</li>
          </ol>
          <el-divider />
          <h4>特点</h4>
          <ul class="tips-list">
            <li>有据可循：回答基于真实馆藏</li>
            <li>可溯源：每条结论标注引用来源</li>
            <li>抗幻觉：约束模型不编造图书</li>
          </ul>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { MagicStick, ChatLineSquare } from '@element-plus/icons-vue'
import { ragStream } from '@/api'
import { ElMessage } from 'element-plus'

const ragQuestion = ref('')
const asking = ref(false)       // 整体进行中（禁用按钮）
const thinking = ref(false)     // 推理阶段
const streaming = ref(false)    // 正在逐字输出答案
const thinkingText = ref('')    // 推理过程预览（截断）
const answerText = ref('')      // 流式累积的答案
const sources = ref([])         // 引用来源
const ragResult = ref(null)     // 完成后的元信息（mock 等）
const elapsed = ref('0.0')      // 思考计时（秒）
const thinkingLabel = computed(() =>
  Number(elapsed.value) >= 3
    ? '真实模型生成中，首字可能稍慢…'
    : 'AI 正在组织答案…'
)
let timer = null

const startTimer = () => {
  elapsed.value = '0.0'
  const t0 = Date.now()
  timer = setInterval(() => { elapsed.value = ((Date.now() - t0) / 1000).toFixed(1) }, 100)
}
const stopTimer = () => { if (timer) { clearInterval(timer); timer = null } }

const examples = [
  '有没有适合入门人工智能的书？',
  '推荐一本江南题材的小说',
  '有哪些经典文学作品',
  '数据结构相关的教材怎么选'
]

const handleAsk = async () => {
  if (!ragQuestion.value.trim()) {
    ElMessage.warning('请输入你的问题')
    return
  }

  asking.value = true
  thinking.value = true
  streaming.value = false
  thinkingText.value = ''
  answerText.value = ''
  sources.value = []
  ragResult.value = null
  startTimer()

  try {
    await ragStream(ragQuestion.value, {
      onContext: (ctx) => {
        // 秒回：先展示检索到的引用来源
        sources.value = ctx.sources || []
      },
      onThinking: (text) => {
        thinking.value = true
        // 只保留尾部，避免过长
        thinkingText.value = (thinkingText.value + text).slice(-120)
      },
      onDelta: (text) => {
        thinking.value = false
        streaming.value = true
        stopTimer()
        answerText.value += text
      },
      onDone: (meta) => {
        streaming.value = false
        thinking.value = false
        ragResult.value = { mock: !!meta.mock }
      }
    })
  } catch (error) {
    ElMessage.error('AI 问答失败：' + (error.message || error))
    if (!answerText.value) ragResult.value = null
  } finally {
    stopTimer()
    asking.value = false
    thinking.value = false
    streaming.value = false
  }
}
</script>

<style scoped>
.rag-page {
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

.rag-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.rag-header span {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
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

.rag-btn {
  width: 100%;
  margin-top: 20px;
}

.rag-answer-block {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--border-line);
}

/* 进度指示 */
.rag-progress {
  margin-top: 18px;
  padding: 14px 16px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.prog-step {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: var(--text-secondary);
}
.prog-step.done {
  color: var(--text-primary);
}
.prog-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--neon-cyan);
  flex-shrink: 0;
  box-shadow: 0 0 6px var(--neon-cyan);
}
.prog-dot.spin {
  background: transparent;
  border: 2px solid var(--neon-cyan);
  border-top-color: transparent;
  box-shadow: none;
  animation: prog-spin 0.7s linear infinite;
}
@keyframes prog-spin { to { transform: rotate(360deg); } }

.cursor {
  display: inline-block;
  margin-left: 2px;
  color: var(--neon-cyan);
  animation: cursor-blink 1s step-end infinite;
}
@keyframes cursor-blink { 50% { opacity: 0; } }

.rag-answer {
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-left: 3px solid var(--neon-cyan);
  border-radius: 8px;
  padding: 16px 18px;
  color: var(--text-primary);
  line-height: 1.8;
  white-space: pre-wrap;
  margin-top: 12px;
}

.rag-sources {
  margin-top: 16px;
}

.rag-sources-title {
  color: var(--neon-cyan);
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}

.rag-sources ol {
  margin: 0;
  padding-left: 20px;
  color: var(--text-secondary);
}

.rag-sources li {
  padding: 4px 0;
  line-height: 1.6;
}

.rag-source-tag {
  margin-left: 8px;
}

.tips-card {
  background: var(--bg-elevated) !important;
}

.tips-card h4 {
  margin-bottom: 12px;
  color: var(--neon-cyan);
}

.rag-steps {
  margin: 0 0 4px;
  padding-left: 20px;
  color: var(--text-secondary);
}

.rag-steps li {
  padding: 5px 0;
  font-size: 14px;
  line-height: 1.6;
}

.tips-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.tips-list li {
  padding: 5px 0;
  font-size: 14px;
  color: var(--text-secondary);
}
</style>
