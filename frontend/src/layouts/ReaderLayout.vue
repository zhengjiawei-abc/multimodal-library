<template>
  <div id="app" class="tech-bg">
    <!-- 顶部导航栏 -->
    <header class="top-bar">
      <div class="brand" @click="router.push('/')">
        <div class="brand-logo">AI</div>
        <span class="brand-name">智核图书馆</span>
      </div>

      <div class="top-search">
        <el-icon class="search-icon"><Search /></el-icon>
        <input
          v-model="quickQuery"
          class="search-input"
          placeholder="搜索图书单元 / 输入自然语言..."
          @keyup.enter="doQuickSearch"
        />
      </div>

      <div class="top-actions">
        <template v-if="auth.isLoggedIn.value">
          <span class="user-id">
            {{ auth.state.username }}
            <span class="role-chip" :class="{ admin: auth.isAdmin.value }">
              {{ auth.isAdmin.value ? '管理员' : '读者' }}
            </span>
          </span>
          <span class="conn-status" :class="{ online: online }">
            [{{ online ? '已连接' : '断开连接' }}]
          </span>
          <el-icon class="action-icon" title="我的借阅" @click="router.push('/my-borrows')"><Notebook /></el-icon>
          <el-icon class="action-icon" title="个人中心" @click="router.push('/profile')"><User /></el-icon>
          <el-icon
            v-if="auth.isAdmin.value"
            class="action-icon"
            title="管理后台"
            @click="router.push('/admin')"
          ><Cpu /></el-icon>
          <span class="logout-btn" @click="handleLogout">退出</span>
        </template>
        <template v-else>
          <span class="conn-status" :class="{ online: online }">
            [{{ online ? '已连接' : '断开连接' }}]
          </span>
          <span class="login-btn" @click="router.push('/login')">
            <el-icon><User /></el-icon> 登录
          </span>
        </template>
      </div>
    </header>

    <div class="body-layout">
      <!-- 左侧分类导航 -->
      <aside class="side-nav">
        <div class="nav-section-title">类别扫描</div>

        <nav class="nav-menu">
          <router-link
            v-for="item in visibleNavItems"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: route.path === item.path }"
          >
            <el-icon class="nav-item-icon"><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </router-link>
        </nav>

        <div class="sys-status">
          <div class="sys-status-title">系统状态</div>
          <div class="sys-status-row">
            <span>网络</span>
            <span class="status-ok">稳定</span>
          </div>
          <div class="sys-status-row">
            <span>AI 核心</span>
            <span class="status-ok">在线</span>
          </div>
        </div>
      </aside>

      <!-- 主内容区 -->
      <main class="main-content">
        <slot />
      </main>
    </div>

    <!-- AI 多模态智能助手 -->
    <AiAgentDock />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Search, Notebook, User, Cpu, Close,
  Monitor, Camera, Histogram, DataAnalysis, Tickets, MagicStick, Share, Collection, Bell, Aim, Menu
} from '@element-plus/icons-vue'
import auth from '@/store/auth'
import { ElMessage } from 'element-plus'
import AiAgentDock from '@/components/AiAgentDock.vue'

const router = useRouter()
const route = useRoute()

const online = ref(true)
const quickQuery = ref('')

const baseNavItems = [
  { path: '/', label: '馆藏总览', icon: Monitor },
  { path: '/search', label: '智能检索', icon: Search },
  { path: '/rag', label: 'AI 问答', icon: MagicStick },
  { path: '/graph', label: '知识图谱', icon: Share },
  { path: '/vision', label: '视觉归还', icon: Camera },
  { path: '/rank', label: '热门榜单', icon: Histogram }
]

// 读者端导航：登录后追加「我的借阅」
const visibleNavItems = computed(() => {
  const items = [...baseNavItems]
  if (auth.isLoggedIn.value) {
    items.unshift({ path: '/dashboard', label: '读者工作台', icon: Menu })
    items.push({ path: '/my-shelf', label: '我的书架', icon: Collection })
    items.push({ path: '/my-borrows', label: '我的借阅', icon: Tickets })
    items.push({ path: '/reservations', label: '我的预约', icon: Bell })
    items.push({ path: '/reading-plan', label: '阅读计划', icon: Aim })
  }
  return items
})

const doQuickSearch = () => {
  if (!quickQuery.value.trim()) return
  router.push({ path: '/search', query: { q: quickQuery.value } })
}

const handleLogout = () => {
  auth.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
#app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* ===== 顶栏 ===== */
.top-bar {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 24px;
  background: var(--bg-panel);
  border-bottom: 1px solid var(--border-line);
  box-shadow: 0 2px 20px rgba(0, 0, 0, 0.4);
  position: sticky;
  top: 0;
  z-index: 100;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 220px;
  cursor: pointer;
}
.brand-logo {
  width: 38px; height: 38px;
  display: grid; place-items: center;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  border-radius: 8px;
  font-weight: 800;
  color: #04121f;
  box-shadow: var(--glow-cyan);
}
.brand-name { font-size: 20px; font-weight: 700; color: var(--text-primary); }

.top-search {
  flex: 1;
  max-width: 620px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 22px;
  padding: 8px 18px;
  transition: all 0.3s;
}
.top-search:focus-within {
  border-color: var(--neon-cyan);
  box-shadow: var(--glow-cyan);
}
.search-icon { color: var(--text-muted); }
.search-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  color: var(--text-primary);
  font-size: 14px;
}
.search-input::placeholder { color: var(--text-muted); }

.top-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 220px;
  justify-content: flex-end;
}
.user-id { font-size: 13px; color: var(--text-secondary); display: flex; align-items: center; gap: 6px; }
.role-chip {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 6px;
  background: rgba(141,162,192,0.15);
  color: var(--text-secondary);
}
.role-chip.admin {
  background: rgba(177,74,237,0.18);
  color: var(--neon-purple);
  border: 1px solid var(--neon-purple);
}
.login-btn, .logout-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  cursor: pointer;
  padding: 6px 14px;
  border-radius: 8px;
  transition: all 0.2s;
}
.login-btn {
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-weight: 700;
}
.login-btn:hover { box-shadow: var(--glow-cyan); }
.logout-btn { color: var(--text-secondary); border: 1px solid var(--border-line); }
.logout-btn:hover { color: var(--neon-pink); border-color: var(--neon-pink); }
.conn-status { font-size: 13px; color: var(--neon-pink); font-weight: 600; }
.conn-status.online { color: var(--neon-green); }
.action-icon {
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 18px;
  transition: color 0.2s;
}
.action-icon:hover { color: var(--neon-cyan); }

/* ===== 主体布局 ===== */
.body-layout { flex: 1; display: flex; }

.side-nav {
  width: 240px;
  background: var(--bg-panel);
  border-right: 1px solid var(--border-line);
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
}
.nav-section-title {
  color: var(--neon-pink);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 2px;
  margin-bottom: 20px;
  padding-left: 8px;
}
.nav-menu { display: flex; flex-direction: column; gap: 6px; }
.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 15px;
  transition: all 0.25s;
}
.nav-item:hover { background: var(--bg-card-hover); color: var(--text-primary); }
.nav-item.active {
  background: linear-gradient(90deg, rgba(45,226,230,0.15), transparent);
  color: var(--neon-cyan);
  box-shadow: inset 3px 0 0 var(--neon-cyan);
}
.nav-item-icon { font-size: 18px; }

.sys-status {
  margin-top: auto;
  padding: 16px 8px 0;
  border-top: 1px dashed var(--border-line);
}
.sys-status-title {
  color: var(--text-muted);
  font-size: 12px;
  letter-spacing: 2px;
  margin-bottom: 12px;
}
.sys-status-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.status-ok { color: var(--neon-green); font-weight: 600; }

.main-content {
  flex: 1;
  overflow-y: auto;
  height: calc(100vh - 64px);
}

/* ===== AI 助手 ===== */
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
.ai-orb-face { font-size: 28px; }

.ai-panel {
  position: fixed;
  right: 28px;
  bottom: 100px;
  width: 300px;
  background: var(--bg-card);
  border: 1px solid var(--border-glow);
  border-radius: 14px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.6), var(--glow-cyan);
  z-index: 200;
  overflow: hidden;
}
.ai-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  border-bottom: 1px solid var(--border-line);
}
.ai-close { cursor: pointer; color: var(--text-muted); }
.ai-close:hover { color: var(--neon-pink); }
.ai-panel-body { padding: 16px 18px; }
.ai-msg { color: var(--text-secondary); font-size: 14px; margin-bottom: 12px; }
.ai-tips { list-style: none; display: flex; flex-direction: column; gap: 10px; }
.ai-tips li {
  padding: 10px 14px;
  background: var(--bg-elevated);
  border-radius: 8px;
  color: var(--text-primary);
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}
.ai-tips li:hover { background: var(--bg-card-hover); color: var(--neon-cyan); }

.slide-up-enter-active, .slide-up-leave-active { transition: all 0.3s ease; }
.slide-up-enter-from, .slide-up-leave-to { opacity: 0; transform: translateY(20px); }
</style>
