<template>
  <div ref="chartEl" class="graph-canvas" :style="{ height: height + 'px' }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  // { nodes:[{id,name,type,category,symbolSize,bookId}], links:[{source,target,relation,value}], categories:[] }
  data: { type: Object, default: () => ({ nodes: [], links: [], categories: [] }) },
  height: { type: Number, default: 480 }
})
const emit = defineEmits(['node-click'])

const chartEl = ref(null)
let chart = null

const RELATION_LABEL = {
  WROTE: '著作',
  BELONGS_TO: '属于',
  ABOUT: '主题',
  SIMILAR_TO: '相似',
  CO_BORROWED: '共借'
}
const PALETTE = ['#22d3ee', '#a78bfa', '#34d399', '#fbbf24', '#f472b6']

function buildOption() {
  const data = props.data || { nodes: [], links: [], categories: [] }
  const categories = (data.categories || []).map((c, i) => ({
    name: c,
    itemStyle: { color: PALETTE[i % PALETTE.length] }
  }))

  return {
    backgroundColor: 'transparent',
    tooltip: {
      formatter: (p) => {
        if (p.dataType === 'edge') {
          return `${RELATION_LABEL[p.data.relation] || p.data.relation}`
        }
        return `${p.data.name}<br/><span style="color:#888">${p.data.type}</span>`
      }
    },
    legend: [{
      data: categories.map(c => c.name),
      textStyle: { color: '#9ca3af' },
      top: 8
    }],
    series: [{
      type: 'graph',
      layout: 'force',
      roam: true,
      draggable: true,
      categories,
      label: {
        show: true,
        position: 'right',
        color: '#e5e7eb',
        fontSize: 11,
        formatter: (p) => p.data.name
      },
      force: {
        repulsion: 220,
        edgeLength: [60, 140],
        gravity: 0.08
      },
      lineStyle: { color: 'source', opacity: 0.45, curveness: 0.12, width: 1.2 },
      emphasis: {
        focus: 'adjacency',
        lineStyle: { width: 3 },
        label: { fontSize: 13 }
      },
      data: (data.nodes || []).map(n => ({
        id: n.id,
        name: n.name,
        category: n.category,
        symbolSize: n.symbolSize || 18,
        type: n.type,
        bookId: n.bookId
      })),
      links: (data.links || []).map(l => ({
        source: l.source,
        target: l.target,
        relation: l.relation,
        value: l.value,
        lineStyle: { width: Math.min(4, 1 + (l.value || 1) * 0.4) }
      }))
    }]
  }
}

function render() {
  if (!chart) return
  chart.setOption(buildOption(), true)
}

function resize() { chart && chart.resize() }

onMounted(() => {
  nextTick(() => {
    chart = echarts.init(chartEl.value, 'dark')
    render()
    chart.on('click', (p) => {
      if (p.dataType === 'node') emit('node-click', p.data)
    })
    window.addEventListener('resize', resize)
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart && chart.dispose()
  chart = null
})

watch(() => props.data, render, { deep: true })
</script>

<style scoped>
.graph-canvas { width: 100%; }
</style>
