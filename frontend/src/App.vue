<template>
  <!-- 全屏页面（登录页）：不套任何门户框架 -->
  <div v-if="layout === 'fullscreen'" id="app" class="tech-bg fullscreen-shell">
    <router-view />
  </div>

  <!-- 管理端门户 -->
  <AdminLayout v-else-if="layout === 'admin'">
    <router-view />
  </AdminLayout>

  <!-- 读者端门户（默认） -->
  <ReaderLayout v-else>
    <router-view />
  </ReaderLayout>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import ReaderLayout from '@/layouts/ReaderLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

const route = useRoute()

// 由路由 meta 决定使用哪个门户外壳
const layout = computed(() => {
  if (route.meta.fullscreen) return 'fullscreen'
  if (route.meta.portal === 'admin') return 'admin'
  return 'reader'
})
</script>
