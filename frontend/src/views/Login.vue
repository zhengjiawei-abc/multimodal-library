<template>
  <div class="login-page">
    <div class="login-card fade-in-up">
      <div class="login-brand">
        <div class="brand-logo">AI</div>
        <h1 class="neon-title">智核图书馆</h1>
        <p class="mono-label">MULTIMODAL_LIBRARY_ACCESS</p>
      </div>

      <div class="tab-switch">
        <button :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
        <button :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
      </div>

      <form class="login-form" @submit.prevent="submit">
        <div class="field">
          <label>用户名</label>
          <input v-model="form.username" autocomplete="username" placeholder="请输入用户名" />
        </div>
        <div class="field">
          <label>密码</label>
          <input
            v-model="form.password"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
          />
        </div>
        <div v-if="mode === 'register'" class="field">
          <label>角色</label>
          <select v-model="form.role">
            <option value="reader">读者</option>
            <option value="admin">管理员</option>
          </select>
        </div>

        <button class="submit-btn" type="submit" :disabled="busy">
          {{ busy ? '处理中...' : (mode === 'login' ? '登 录' : '注 册') }}
        </button>
      </form>

      <div class="login-hint">
        <span class="mono-label">测试账号</span>
        <div class="hint-chips">
          <button class="chip" @click="fill('demo')">demo / demo123</button>
          <button class="chip" @click="fill('librarian')">librarian / demo123 (管理员)</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'

const router = useRouter()
const route = useRoute()
const mode = ref('login')
const busy = ref(false)
const form = reactive({ username: '', password: '', role: 'reader' })

const fill = (who) => {
  form.username = who
  form.password = 'demo123'
}

const submit = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  busy.value = true
  try {
    if (mode.value === 'login') {
      await auth.login(form.username, form.password)
      ElMessage.success('登录成功')
    } else {
      await auth.register(form.username, form.password, form.role)
      ElMessage.success('注册成功，已自动登录')
    }
    // 跳转优先级：redirect 查询参数 > 管理员进管理端 > 读者进首页
    const redirect = route.query.redirect
    if (redirect) {
      router.push(String(redirect))
    } else if (auth.isAdmin.value) {
      router.push('/admin')
    } else {
      router.push('/')
    }
  } catch (e) {
    const status = e.response?.status
    if (mode.value === 'login' && status === 401) {
      ElMessage.error('用户名或密码错误')
    } else if (mode.value === 'register' && status === 400) {
      ElMessage.error('用户名已存在')
    } else {
      ElMessage.error('操作失败：' + (e.message || '网络错误'))
    }
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 40px 20px;
}
.login-card {
  width: 100%;
  max-width: 420px;
  background: var(--bg-card);
  border: 1px solid var(--border-line);
  border-radius: 18px;
  padding: 40px 36px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}
.login-brand { text-align: center; margin-bottom: 28px; }
.login-brand .brand-logo {
  width: 56px; height: 56px;
  margin: 0 auto 14px;
  display: grid; place-items: center;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  border-radius: 12px;
  font-weight: 800; font-size: 22px;
  color: #04121f;
  box-shadow: var(--glow-cyan);
}
.login-brand h1 { font-size: 26px; margin-bottom: 6px; }

.tab-switch {
  display: flex;
  background: var(--bg-elevated);
  border-radius: 10px;
  padding: 4px;
  margin-bottom: 24px;
}
.tab-switch button {
  flex: 1;
  padding: 10px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  border-radius: 8px;
  font-size: 15px;
  transition: all 0.25s;
}
.tab-switch button.active {
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-weight: 700;
}

.login-form { display: flex; flex-direction: column; gap: 16px; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field label { font-size: 13px; color: var(--text-secondary); }
.field input, .field select {
  padding: 11px 14px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 9px;
  color: var(--text-primary);
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}
.field input:focus, .field select:focus { border-color: var(--neon-cyan); }

.submit-btn {
  margin-top: 8px;
  padding: 13px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--neon-cyan), var(--neon-blue));
  color: #04121f;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 4px;
  cursor: pointer;
  transition: all 0.2s;
}
.submit-btn:hover:not(:disabled) { box-shadow: var(--glow-cyan); }
.submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }

.login-hint { margin-top: 24px; padding-top: 20px; border-top: 1px dashed var(--border-line); }
.hint-chips { display: flex; flex-direction: column; gap: 8px; margin-top: 10px; }
.chip {
  padding: 8px 12px;
  background: var(--bg-elevated);
  border: 1px solid var(--border-line);
  border-radius: 8px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.chip:hover { border-color: var(--neon-cyan); color: var(--neon-cyan); }
</style>
