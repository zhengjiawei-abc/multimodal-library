<template>
  <div id="admin-app" class="tech-bg admin-shell">
    <!-- 管理端顶栏 -->
    <header class="admin-top-bar">
      <div class="brand">
        <div class="brand-logo">OPS</div>
        <div class="brand-text">
          <span class="brand-name">智核图书馆</span>
          <span class="brand-sub mono-label">ADMIN_CONSOLE</span>
        </div>
      </div>

      <div class="top-actions">
        <span class="user-id">
          {{ auth.state.username }}
          <span class="role-chip admin">管理员</span>
        </span>
        <span class="reader-link" @click="router.push('/')">
          <el-icon><Back /></el-icon> 返回读者端
        </span>
        <span class="logout-btn" @click="handleLogout">退出</span>
      </div>
    </header>

    <div class="admin-body">
      <!-- 管理端侧边导航 -->
      <aside class="admin-side-nav">
        <div class="nav-section-title">运营控制台</div>
        <nav class="nav-menu">
          <router-link
            v-for="item in navItems"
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
          <div class="sys-status-title">SERVICE_STATUS</div>
          <div class="sys-status-row"><span>API</span><span class="status-ok">在线</span></div>
          <div class="sys-status-row"><span>缓存</span><span class="status-ok">Redis OK</span></div>
        </div>
      </aside>

      <main class="admin-content">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup>
import { useRouter, useRoute } from 'vue-router'
import { Odometer, Reading, User, Tickets, Back, TrendCharts } from '@element-plus/icons-vue'
import auth from '@/store/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()

const navItems = [
  { path: '/admin', label: '运营仪表盘', icon: Odometer },
  { path: '/admin/books', label: '图书管理', icon: Reading },
  { path: '/admin/users', label: '用户管理', icon: User },
  { path: '/admin/borrows', label: '借阅流水', icon: Tickets },
  { path: '/admin/reports', label: '运营分析', icon: TrendCharts }
]

const handleLogout = () => {
  auth.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
#admin-app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.admin-top-bar {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: var(--bg-panel);
  border-bottom: 1px solid var(--border-line);
  box-shadow: 0 2px 20px rgba(0, 0, 0, 0.4);
  position: sticky;
  top: 0;
  z-index: 100;
}
.brand { display: flex; align-items: center; gap: 12px; }
.brand-logo {
  width: 42px; height: 38px;
  display: grid; place-items: center;
  background: linear-gradient(135deg, var(--neon-purple), var(--neon-blue));
  border-radius: 8px;
  font-weight: 800; font-size: 13px;
  color: #fff;
  box-shadow: 0 0 14px rgba(177,74,237,0.6);
}
.brand-text { display: flex; flex-direction: column; }
.brand-name { font-size: 18px; font-weight: 700; color: var(--text-primary); }
.brand-sub { font-size: 11px; }

.top-actions { display: flex; align-items: center; gap: 16px; }
.user-id { font-size: 13px; color: var(--text-secondary); display: flex; align-items: center; gap: 6px; }
.role-chip {
  font-size: 11px; padding: 2px 8px; border-radius: 6px;
}
.role-chip.admin {
  background: rgba(177,74,237,0.18);
  color: var(--neon-purple);
  border: 1px solid var(--neon-purple);
}
.reader-link, .logout-btn {
  display: flex; align-items: center; gap: 4px;
  font-size: 13px; cursor: pointer;
  padding: 6px 14px; border-radius: 8px;
  border: 1px solid var(--border-line);
  color: var(--text-secondary);
  transition: all 0.2s;
}
.reader-link:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }
.logout-btn:hover { color: var(--neon-pink); border-color: var(--neon-pink); }

.admin-body { flex: 1; display: flex; }
.admin-side-nav {
  width: 230px;
  background: var(--bg-panel);
  border-right: 1px solid var(--border-line);
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
}
.nav-section-title {
  color: var(--neon-purple);
  font-size: 13px; font-weight: 700; letter-spacing: 2px;
  margin-bottom: 20px; padding-left: 8px;
}
.nav-menu { display: flex; flex-direction: column; gap: 6px; }
.nav-item {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 14px; border-radius: 10px;
  color: var(--text-secondary); text-decoration: none;
  font-size: 15px; transition: all 0.25s;
}
.nav-item:hover { background: var(--bg-card-hover); color: var(--text-primary); }
.nav-item.active {
  background: linear-gradient(90deg, rgba(177,74,237,0.18), transparent);
  color: var(--neon-purple);
  box-shadow: inset 3px 0 0 var(--neon-purple);
}
.nav-item-icon { font-size: 18px; }

.sys-status { margin-top: auto; padding: 16px 8px 0; border-top: 1px dashed var(--border-line); }
.sys-status-title { color: var(--text-muted); font-size: 12px; letter-spacing: 2px; margin-bottom: 12px; }
.sys-status-row { display: flex; justify-content: space-between; font-size: 13px; color: var(--text-secondary); margin-bottom: 8px; }
.status-ok { color: var(--neon-green); font-weight: 600; }

.admin-content {
  flex: 1;
  overflow-y: auto;
  height: calc(100vh - 64px);
}
</style>
