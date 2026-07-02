import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import './styles/theme.css'
import auth from './store/auth'
import Home from './views/Home.vue'
import NLPSearch from './views/NLPSearch.vue'
import RagChat from './views/RagChat.vue'
import KnowledgeGraph from './views/KnowledgeGraph.vue'
import VisionReturn from './views/VisionReturn.vue'
import SystemInfo from './views/SystemInfo.vue'
import BookRank from './views/BookRank.vue'
import Login from './views/Login.vue'
import ReaderDashboard from './views/ReaderDashboard.vue'
import ReadingPlan from './views/ReadingPlan.vue'
import Reservations from './views/Reservations.vue'
import MyBorrows from './views/MyBorrows.vue'
import MyShelf from './views/MyShelf.vue'
import BookDetail from './views/BookDetail.vue'
import Profile from './views/Profile.vue'
import AdminDashboard from './views/admin/AdminDashboard.vue'
import AdminBooks from './views/admin/AdminBooks.vue'
import AdminUsers from './views/admin/AdminUsers.vue'
import AdminBorrows from './views/admin/AdminBorrows.vue'
import AdminReports from './views/admin/AdminReports.vue'

const routes = [
  // ===== 读者端门户 =====
  { path: '/', component: Home },
  { path: '/dashboard', component: ReaderDashboard, meta: { requiresAuth: true } },
  { path: '/search', component: NLPSearch },
  { path: '/rag', component: RagChat },
  { path: '/graph', component: KnowledgeGraph },
  { path: '/vision', component: VisionReturn, meta: { requiresAuth: true } },
  { path: '/rank', component: BookRank },
  { path: '/system', component: SystemInfo },
  { path: '/book/:id', component: BookDetail },
  { path: '/my-borrows', component: MyBorrows, meta: { requiresAuth: true } },
  { path: '/my-shelf', component: MyShelf, meta: { requiresAuth: true } },
  { path: '/reservations', component: Reservations, meta: { requiresAuth: true } },
  { path: '/reading-plan', component: ReadingPlan, meta: { requiresAuth: true } },
  { path: '/profile', component: Profile, meta: { requiresAuth: true } },

  // ===== 登录页（全屏，无门户外壳）=====
  { path: '/login', component: Login, meta: { fullscreen: true } },

  // ===== 管理端门户 =====
  { path: '/admin', component: AdminDashboard, meta: { portal: 'admin', requiresAuth: true, requiresAdmin: true } },
  { path: '/admin/books', component: AdminBooks, meta: { portal: 'admin', requiresAuth: true, requiresAdmin: true } },
  { path: '/admin/users', component: AdminUsers, meta: { portal: 'admin', requiresAuth: true, requiresAdmin: true } },
  { path: '/admin/borrows', component: AdminBorrows, meta: { portal: 'admin', requiresAuth: true, requiresAdmin: true } },
  { path: '/admin/reports', component: AdminReports, meta: { portal: 'admin', requiresAuth: true, requiresAdmin: true } }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：登录与管理员权限控制
router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth && !auth.isLoggedIn.value) {
    next({ path: '/login', query: { redirect: to.fullPath } })
  } else if (to.meta.requiresAdmin && !auth.isAdmin.value) {
    next({ path: '/' })
  } else {
    next()
  }
})

const app = createApp(App)

// 注册所有 Element Plus 图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(ElementPlus)
app.use(router)
app.mount('#app')
