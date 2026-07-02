<template>
  <!-- 悬浮球 -->
  <div class="ai-orb" :class="{ open: open }" @click="toggle">
    <div class="ai-orb-face">🤖</div>
  </div>

  <!-- 对话面板 -->
  <transition name="dock-slide">
    <div v-if="open" class="ai-dock">
      <div class="ai-dock-header">
        <div class="ai-dock-title">
          <span class="neon-dot"></span>
          <span class="neon-title">AI 智库助手</span>
          <el-tag v-if="lastIntent" size="small" effect="dark" class="intent-tag">{{ intentLabel(lastIntent) }}</el-tag>
        </div>
        <el-icon class="ai-close" @click="open = false"><Close /></el-icon>
      </div>

      <div ref="scrollEl" class="ai-dock-body">
        <template v-for="(m, i) in messages" :key="i">
          <!-- 用户消息 -->
          <div v-if="m.role === 'user'" class="msg user">
            <div class="bubble">
              <img v-if="m.image" :src="m.image" class="msg-image" />
              <span v-if="m.text">{{ m.text }}</span>
            </div>
          </div>

          <!-- 助手消息 -->
          <div v-else class="msg bot">
            <div class="bubble">
              <p class="bot-answer">{{ m.text }}</p>

              <!-- 图书卡片 -->
              <div v-if="m.books && m.books.length" class="hit-list">
                <div
                  v-for="b in m.books"
                  :key="b.id || b.title"
                  class="hit-card"
                  @click="goBook(b)"
                >
                  <div class="hit-title">《{{ b.title }}》</div>
                  <div class="hit-meta">
                    <span v-if="b.author">{{ b.author }}</span>
                    <span v-if="b.category" class="hit-cat">{{ b.category }}</span>
                  </div>
                  <div v-if="b.reason" class="hit-reason">{{ b.reason }}</div>
                </div>
              </div>

              <!-- 关系子图入口 -->
              <div v-if="m.graph && m.graph.nodes && m.graph.nodes.length" class="graph-hint" @click="openGraph(m.graph)">
                <el-icon><Share /></el-icon>
                <span>查看本轮知识图谱关系（{{ m.graph.nodes.length }} 节点 / {{ m.graph.links.length }} 关系）</span>
              </div>
            </div>
          </div>
        </template>

        <div v-if="loading" class="msg bot">
          <div class="bubble typing"><span></span><span></span><span></span></div>
        </div>
      </div>

      <!-- 快捷意图 -->
      <div v-if="messages.length <= 1" class="quick-chips">
        <span v-for="q in quickPrompts" :key="q" class="chip" @click="sendText(q)">{{ q }}</span>
      </div>

      <!-- 输入区 -->
      <div class="ai-dock-input">
        <div v-if="pendingImage" class="pending-image">
          <img :src="pendingImage" />
          <el-icon class="remove-img" @click="pendingImage = null"><Close /></el-icon>
        </div>
        <div class="input-row">
          <el-icon class="tool-btn" title="上传封面图" @click="pickImage"><Picture /></el-icon>
          <input ref="fileEl" type="file" accept="image/*" hidden @change="onFile" />
          <input
            v-model="draft"
            class="text-input"
            placeholder="问我找书、馆藏问答，或传一张封面图…"
            @keyup.enter="send"
          />
          <el-icon class="send-btn" :class="{ active: canSend }" @click="send"><Promotion /></el-icon>
        </div>
      </div>
    </div>
  </transition>

  <!-- 关系子图弹窗 -->
  <el-dialog v-model="graphDialog" title="知识图谱 · 本轮关系" width="680px" align-center>
    <GraphCanvas v-if="graphDialog" :data="dialogGraph" :height="420" />
    <template #footer>
      <el-button @click="graphDialog = false">关闭</el-button>
      <el-button type="primary" @click="goGraphPage">在图谱页查看全部</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Close, Picture, Promotion, Share } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { agentChat } from '@/api'
import auth from '@/store/auth'
import GraphCanvas from '@/components/GraphCanvas.vue'

const router = useRouter()

const open = ref(false)
const draft = ref('')
const loading = ref(false)
const pendingImage = ref(null)   // data URL
const messages = ref([
  { role: 'bot', text: '你好，我是图书馆 AI 助手。可以帮你找书、回答馆藏问题、按知识图谱推荐相似书，也能识别封面图。' }
])
const lastIntent = ref('')
const scrollEl = ref(null)
const fileEl = ref(null)

const graphDialog = ref(false)
const dialogGraph = ref({ nodes: [], links: [], categories: [] })

const quickPrompts = [
  '推荐人工智能入门的书',
  '红楼梦讲了什么',
  '和《深度学习入门》类似的书',
  '有没有讲江南文化的小说'
]

const canSend = computed(() => !loading.value && (draft.value.trim() || pendingImage.value))

const intentLabel = (intent) => ({
  SEARCH: '语义找书',
  RAG: '图谱问答',
  RELATED: '关系推荐',
  VISION: '封面识别',
  CHAT: '对话'
}[intent] || intent)

function toggle() {
  open.value = !open.value
  if (open.value) scrollToBottom()
}

function scrollToBottom() {
  nextTick(() => {
    if (scrollEl.value) scrollEl.value.scrollTop = scrollEl.value.scrollHeight
  })
}

function pickImage() {
  fileEl.value?.click()
}

function onFile(e) {
  const file = e.target.files?.[0]
  if (!file) return
  if (file.size > 8 * 1024 * 1024) {
    ElMessage.warning('图片请小于 8MB')
    return
  }
  const reader = new FileReader()
  reader.onload = () => { pendingImage.value = reader.result }
  reader.readAsDataURL(file)
  e.target.value = ''
}

function sendText(text) {
  draft.value = text
  send()
}

async function send() {
  if (!canSend.value) return
  const text = draft.value.trim()
  const image = pendingImage.value

  messages.value.push({ role: 'user', text, image })
  draft.value = ''
  pendingImage.value = null
  loading.value = true
  scrollToBottom()

  try {
    const { data } = await agentChat(text, {
      imageBase64: image,
      userId: auth.state.userId || null
    })
    lastIntent.value = data.intent
    messages.value.push({
      role: 'bot',
      text: data.answer,
      books: data.books || [],
      graph: data.graph || null
    })
  } catch (err) {
    messages.value.push({
      role: 'bot',
      text: '出错了：' + (err.response?.data?.message || err.message || '请求失败')
    })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

function goBook(b) {
  if (!b.id) return
  open.value = false
  router.push(`/book/${b.id}`)
}

function openGraph(graph) {
  dialogGraph.value = graph
  graphDialog.value = true
}

function goGraphPage() {
  graphDialog.value = false
  open.value = false
  router.push('/graph')
}
</script>

<style scoped>
.ai-orb {
  position: fixed;
  right: 28px;
  bottom: 28px;
  width: 60px; height: 60px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue));
  display: grid; place-items: center;
  cursor: pointer;
  z-index: 200;
  animation: pulse-glow 2.5s infinite;
  transition: transform 0.3s;
}
.ai-orb:hover { transform: scale(1.1); }
.ai-orb.open { transform: scale(0.9); opacity: 0.85; }
.ai-orb-face { font-size: 28px; }

.ai-dock {
  position: fixed;
  right: 28px;
  bottom: 100px;
  width: 380px;
  max-width: calc(100vw - 40px);
  height: 560px;
  max-height: calc(100vh - 140px);
  display: flex;
  flex-direction: column;
  background: var(--bg-card);
  border: 1px solid var(--border-glow);
  border-radius: 16px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.6), var(--glow-cyan);
  z-index: 200;
  overflow: hidden;
}

.ai-dock-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  border-bottom: 1px solid var(--border-line);
}
.ai-dock-title { display: flex; align-items: center; gap: 8px; }
.neon-dot {
  width: 8px; height: 8px; border-radius: 50%;
  background: var(--neon-green);
  box-shadow: 0 0 8px var(--neon-green);
}
.intent-tag { margin-left: 4px; }
.ai-close { cursor: pointer; color: var(--text-muted); }
.ai-close:hover { color: var(--neon-pink); }

.ai-dock-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.msg { display: flex; }
.msg.user { justify-content: flex-end; }
.msg.bot { justify-content: flex-start; }

.bubble {
  max-width: 86%;
  padding: 10px 13px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}
.msg.user .bubble {
  background: linear-gradient(135deg, var(--neon-blue), var(--neon-purple));
  color: #fff;
  border-bottom-right-radius: 4px;
}
.msg.bot .bubble {
  background: var(--bg-elevated);
  color: var(--text-primary);
  border: 1px solid var(--border-line);
  border-bottom-left-radius: 4px;
}
.bot-answer { margin: 0; white-space: pre-wrap; }
.msg-image { max-width: 160px; border-radius: 8px; display: block; margin-bottom: 6px; }

.hit-list { margin-top: 10px; display: flex; flex-direction: column; gap: 8px; }
.hit-card {
  padding: 8px 10px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.hit-card:hover { border-color: var(--neon-cyan); box-shadow: var(--glow-cyan); }
.hit-title { font-size: 13px; font-weight: 600; color: var(--text-primary); }
.hit-meta { font-size: 12px; color: var(--text-secondary); display: flex; gap: 8px; margin-top: 2px; }
.hit-cat { color: var(--neon-cyan); }
.hit-reason { font-size: 11px; color: var(--text-muted); margin-top: 3px; }

.graph-hint {
  margin-top: 10px;
  display: flex; align-items: center; gap: 6px;
  font-size: 12px;
  color: var(--neon-cyan);
  cursor: pointer;
  padding: 6px 8px;
  border: 1px dashed var(--border-glow);
  border-radius: 8px;
}
.graph-hint:hover { background: var(--bg-card-hover); }

.typing { display: flex; gap: 4px; align-items: center; }
.typing span {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--neon-cyan);
  animation: blink 1.2s infinite both;
}
.typing span:nth-child(2) { animation-delay: 0.2s; }
.typing span:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink { 0%, 80%, 100% { opacity: 0.2; } 40% { opacity: 1; } }

.quick-chips { padding: 0 16px 8px; display: flex; flex-wrap: wrap; gap: 6px; }
.chip {
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  color: var(--text-secondary);
  cursor: pointer;
}
.chip:hover { color: var(--neon-cyan); border-color: var(--neon-cyan); }

.ai-dock-input { padding: 12px 14px; border-top: 1px solid var(--border-line); }
.pending-image { position: relative; display: inline-block; margin-bottom: 8px; }
.pending-image img { max-height: 60px; border-radius: 6px; display: block; }
.remove-img {
  position: absolute; top: -6px; right: -6px;
  background: var(--bg-card); border-radius: 50%;
  cursor: pointer; color: var(--neon-pink);
}
.input-row { display: flex; align-items: center; gap: 8px; }
.tool-btn, .send-btn {
  font-size: 20px; color: var(--text-muted); cursor: pointer; transition: color 0.2s;
}
.tool-btn:hover { color: var(--neon-cyan); }
.send-btn.active { color: var(--neon-cyan); }
.text-input {
  flex: 1;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 10px;
  padding: 9px 12px;
  color: var(--text-primary);
  font-size: 14px;
  outline: none;
}
.text-input:focus { border-color: var(--neon-cyan); }

.dock-slide-enter-active, .dock-slide-leave-active { transition: all 0.3s ease; }
.dock-slide-enter-from, .dock-slide-leave-to { opacity: 0; transform: translateY(20px); }
</style>


