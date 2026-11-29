<template>
  <el-card>
    <template #header><h2>错题本</h2></template>
    <el-radio-group v-model="filter" @change="page = 0; load()">
      <el-radio-button value="all">全部</el-radio-button>
      <el-radio-button value="open">待掌握</el-radio-button>
      <el-radio-button value="mastered">已掌握</el-radio-button>
    </el-radio-group>
    <div v-loading="loading">
      <el-empty v-if="!rows.length" description="暂无错题" />
      <article v-for="item in rows" :key="item.id" class="item">
        <el-tag :type="item.mastered ? 'success' : 'warning'">{{ item.mastered ? '已掌握' : '待掌握' }}</el-tag>
        <span class="meta">{{ item.sourceType === 'exam' ? '考试' : '资料练习' }} · 错 {{ item.wrongCount }} 次</span>
        <h3>{{ item.question.title }}</h3>
        <p v-if="item.userAnswer">上次答案：{{ item.userAnswer }}</p>
        <el-button text type="primary" @click="active = active === item.id ? null : item.id">{{ active === item.id ? '收起' : '重做' }}</el-button>
        <el-button text type="danger" @click="remove(item.id)">移除</el-button>
        <PracticeAnswer v-if="active === item.id" :question="item.question" :submit="attempt => retry(item.id, attempt)" />
      </article>
    </div>
    <div v-if="page || rows.length === 50" class="pager">
      <el-button :disabled="!page || loading" @click="page--; load()">上一页</el-button>
      <el-button :disabled="rows.length < 50 || loading" @click="page++; load()">下一页</el-button>
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import request from '@/utils/http'
import PracticeAnswer from '@/components/PracticeAnswer.vue'

const rows = ref([])
const filter = ref('all')
const active = ref(null)
const page = ref(0)
const loading = ref(false)
let sequence = 0

async function load() {
  const current = ++sequence
  loading.value = true
  try {
    const response = await request.get('/wrong-book', {params: {filter: filter.value, offset: page.value * 50}})
    if (current === sequence && response?.code === 200) rows.value = response.data
  } catch { /* API errors are handled by the shared client. */ } finally {
    if (current === sequence) loading.value = false
  }
}
async function retry(id, attempt) {
  const result = await request.post('/wrong-book/' + id + '/retry', attempt)
  if (result?.code === 200 && result.data.outcome !== 'review') {
    const row = rows.value.find(item => item.id === id)
    if (row) {
      row.mastered = result.data.outcome === 'correct'
      row.userAnswer = attempt.answer
      if (!row.mastered) row.wrongCount++
    }
  }
  return result
}
async function remove(id) {
  try {
    await ElMessageBox.confirm('将这道题从错题本移除？', '移除错题', {type: 'warning'})
    const result = await request.delete('/wrong-book/' + id)
    if (result?.code === 200) {
      if (rows.value.length === 1 && page.value > 0) page.value--
      await load()
    }
  } catch { /* Dismissed confirmation or API error. */ }
}
onMounted(load)
</script>

<style scoped>
.item { padding: 20px 0; border-bottom: 1px solid #e1e8ef; overflow-wrap: anywhere; }
.item h3 { margin: 10px 0 8px; }
.meta { margin-left: 12px; color: #516579; }
.pager { margin-top: 16px; }
</style>
