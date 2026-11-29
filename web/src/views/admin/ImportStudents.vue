<template>
  <el-card>
    <template #header><h2>从 Excel 导入学生</h2></template>
    <p>支持 .xlsx 和 .xls。读取第一张工作表，学号和姓名为必填列。</p>
    <p>用户名留空时使用学号。已有学号或用户名会跳过。学号有前导零时，请使用文本格式。</p>
    <div class="actions">
      <el-button @click="template">下载 Excel 模板</el-button>
      <input type="file" accept=".xlsx,.xls" aria-label="选择学生名单" @change="file = $event.target.files[0]" />
      <el-button type="primary" :disabled="!file" :loading="busy" @click="submit">导入名单</el-button>
    </div>
    <div v-if="report">
      <h3>导入 {{ report.imported }} 人 · 跳过 {{ report.skipped }} 行 · 无效 {{ report.invalid }} 行</h3>
      <p>未填写初始密码的学生会获得随机密码，仅在本次结果中显示。</p>
      <el-table :data="report.rows" height="450" style="width:100%">
        <el-table-column prop="row" label="行" width="65"/>
        <el-table-column prop="studentNo" label="学号" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="detail" label="结果" />
        <el-table-column prop="temporaryPassword" label="随机初始密码" />
      </el-table>
    </div>
  </el-card>
</template>

<script setup>
import { ref } from 'vue'
import request from '@/utils/http'
const file = ref(null)
const report = ref(null)
const busy = ref(false)

async function template() {
  try {
    const blob = await request.get('/student/importTemplate', {responseType: 'blob'})
    if (!(blob instanceof Blob)) return
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = 'students-template.xlsx'
    anchor.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  } catch { /* API errors are handled by the shared client. */ }
}
async function submit() {
  busy.value = true
  report.value = null
  const data = new FormData()
  data.append('file', file.value)
  try {
    const result = await request.post('/student/importExcel', data, {headers: {'Content-Type': undefined}})
    if (result?.code === 200) report.value = result.data
  } catch { /* API errors are handled by the shared client. */ } finally { busy.value = false }
}
</script>

<style scoped>
.actions { display: flex; align-items: center; flex-wrap: wrap; gap: 16px; margin: 20px 0; }
p { line-height: 1.6; }
</style>
