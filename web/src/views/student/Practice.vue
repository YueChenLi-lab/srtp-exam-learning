<template>
  <el-card>
    <template #header><h2>资料练习</h2></template>
    <p>导入 TXT、Markdown、DOCX 或文字型 PDF，生成可点击的知识图谱和分知识点练习。</p>
    <div class="controls">
      <input type="file" accept=".txt,.md,.docx,.pdf" aria-label="选择练习资料" @change="file = $event.target.files[0]" />
      <el-button type="primary" :loading="busy" :disabled="!file" @click="upload">导入资料并生成</el-button>
      <el-select v-model="activeId" placeholder="打开已导入的资料" style="width: 255px" @change="open">
        <el-option v-for="item in sets" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
    </div>
  </el-card>
  <template v-if="material">
    <el-card class="section">
      <template #header><h3>{{ material.name }} · 知识图谱</h3></template>
      <div ref="canvas" class="graph" aria-label="知识图谱，可缩放并点击知识点" />
      <div class="controls">
        <el-select v-model="point" clearable placeholder="所有知识点" style="width: 240px" aria-label="按知识点筛选练习">
          <el-option v-for="node in nodes" :key="node.id" :value="node.label" :label="node.label" />
        </el-select>
        <span>当前 {{ shown.length }} 道练习题</span>
      </div>
      <p v-if="point && nodes.find(node => node.label === point)" class="excerpt">{{ nodes.find(node => node.label === point).excerpt }}</p>
    </el-card>
    <el-card v-for="question in shown" :key="material.id + ':' + question.id" class="section">
      <el-tag>{{ question.type }}题</el-tag>
      <el-tag type="info" class="category">{{ question.category }}</el-tag>
      <h3 class="question-title">{{ question.title }}</h3>
      <PracticeAnswer :question="question" :submit="attempt => answer(question.id, attempt)" />
    </el-card>
  </template>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/http'
import PracticeAnswer from '@/components/PracticeAnswer.vue'

const file = ref(null)
const sets = ref([])
const activeId = ref(null)
const material = ref(null)
const busy = ref(false)
const point = ref('')
const canvas = ref(null)
let chart
let openSequence = 0
const nodes = computed(() => material.value?.nodes.filter(node => node.kind === '知识点') || [])
const shown = computed(() => material.value?.questions.filter(q => !point.value || q.category === point.value) || [])
const answer = (id, attempt) => request.post('/practice/' + material.value.id + '/questions/' + id + '/answer', attempt)
const resize = () => chart?.resize()

async function loadSets() {
  const result = await request.get('/practice')
  sets.value = result?.data || []
}
async function upload() {
  busy.value = true
  const data = new FormData()
  data.append('file', file.value)
  try {
    const result = await request.post('/practice/import', data, {headers: {'Content-Type': undefined}})
    if (result?.code === 200) {
      openSequence++
      material.value = result.data
      activeId.value = result.data.id
      await loadSets()
    }
  } catch { /* API errors are handled by the shared client. */ } finally { busy.value = false }
}
async function open(id) {
  const sequence = ++openSequence
  try {
    const result = await request.get('/practice/' + id)
    if (sequence === openSequence && result?.code === 200) material.value = result.data
  } catch { /* API errors are handled by the shared client. */ }
}
watch(material, async value => {
  point.value = ''
  await nextTick()
  if (!value || value !== material.value || !canvas.value) return
  if (!chart) {
    chart = echarts.init(canvas.value, undefined, {renderer: 'svg'})
    chart.on('click', item => {
      if (item.dataType === 'node' && item.data.kind === '知识点') point.value = item.data.name
    })
  }
  const categories = ['资料', '章节', '知识点']
  chart.setOption({
    legend: {data: categories},
    color: ['#115291', '#268275', '#527cc6'],
    series: [{
      type: 'graph', layout: 'force', roam: true, draggable: true,
      force: {repulsion: 210, edgeLength: [55, 110], gravity: 0.13},
      categories: categories.map(name => ({name})), label: {show: true, position: 'right', width: 125, overflow: 'truncate'},
      data: value.nodes.map(node => ({id: node.id, name: node.label, kind: node.kind,
        category: categories.indexOf(node.kind), symbolSize: node.kind === '知识点' ? 18 : 29})),
      links: value.edges.map(edge => ({source: edge.source, target: edge.target,
        lineStyle: {type: edge.relation === '提及' ? 'dashed' : 'solid'}}))
    }]
  }, true)
})
onMounted(async () => {
  window.addEventListener('resize', resize)
  try { await loadSets() } catch { /* Shared client displays API errors. */ }
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart?.dispose()
})
</script>

<style scoped>
.controls { display: flex; flex-wrap: wrap; gap: 14px; margin: 16px 0 0; align-items: center; }
.section { margin-top: 16px; }
.graph { height: clamp(320px, 50vh, 460px); margin: 12px 0; }
.excerpt { margin: 12px 0 0; line-height: 1.5; }
.question-title { margin: 9px 0 12px; }
.category { margin-left: 8px; }
</style>
