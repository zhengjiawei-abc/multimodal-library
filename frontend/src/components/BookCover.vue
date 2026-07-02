<template>
  <div class="book-cover-art" :style="rootStyle">
    <!-- 有真实封面图：直接铺图 -->
    <div v-if="coverUrl" class="cover-image" :style="imageStyle"></div>

    <!-- 无封面图：生成式封面（书名 + 作者排版在渐变上）-->
    <div v-else class="cover-generated">
      <div class="cover-spine"></div>
      <div class="cover-texture"></div>
      <div class="cover-body">
        <div class="cover-category">{{ book.category }}</div>
        <div class="cover-title" :style="titleStyle">{{ book.title }}</div>
        <div class="cover-author">{{ book.author }}</div>
      </div>
    </div>

    <slot />
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  book: { type: Object, required: true },
  height: { type: String, default: '200px' }
})

// 封面渐变色池（按 id 稳定取色，保证同一本书每次同色）
const gradients = [
  'linear-gradient(135deg, #1a2a6c, #2de2e6)',
  'linear-gradient(135deg, #41295a, #b14aed)',
  'linear-gradient(135deg, #0f2027, #3a86ff)',
  'linear-gradient(135deg, #16222a, #2ee6a0)',
  'linear-gradient(135deg, #42275a, #ff4d6d)',
  'linear-gradient(135deg, #232526, #ff7e5f)',
  'linear-gradient(135deg, #0b486b, #f56217)'
]

const coverUrl = computed(() => props.book.coverUrl || props.book.cover_url || '')

const seed = computed(() => Number(props.book.id) || 0)

const rootStyle = computed(() => ({
  height: props.height,
  background: gradients[seed.value % gradients.length]
}))

const imageStyle = computed(() => ({
  backgroundImage: `url(${coverUrl.value})`
}))

// 书名越长字号越小，避免溢出
const titleStyle = computed(() => {
  const len = (props.book.title || '').length
  const size = len > 14 ? 17 : len > 9 ? 20 : 24
  return { fontSize: size + 'px' }
})
</script>

<style scoped>
.book-cover-art {
  position: relative;
  overflow: hidden;
  width: 100%;
}

.cover-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
}

/* ===== 生成式封面 ===== */
.cover-generated {
  position: absolute;
  inset: 0;
  display: flex;
}
.cover-spine {
  width: 10px;
  flex-shrink: 0;
  background: rgba(0, 0, 0, 0.28);
  box-shadow: inset -2px 0 4px rgba(0, 0, 0, 0.3);
}
.cover-texture {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 80% 12%, rgba(255, 255, 255, 0.18), transparent 42%),
    repeating-linear-gradient(135deg, rgba(255, 255, 255, 0.04) 0 2px, transparent 2px 9px);
  pointer-events: none;
}
.cover-body {
  flex: 1;
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 18px 16px;
}
.cover-category {
  align-self: flex-start;
  font-size: 11px;
  letter-spacing: 1px;
  padding: 2px 9px;
  border-radius: 5px;
  color: #fff;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.35);
}
.cover-title {
  margin-top: auto;
  font-weight: 800;
  line-height: 1.32;
  color: #fff;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.45);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.cover-author {
  margin-top: 8px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.82);
  text-shadow: 0 1px 6px rgba(0, 0, 0, 0.4);
}
</style>
