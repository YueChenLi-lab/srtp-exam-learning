<template>
  <div>
    <el-space direction="vertical" alignment="left" style="width: 100%">
      <el-card>
        <el-form ref="searchFormRef" :model="searchForm" inline>
          <el-form-item label="题目内容" prop="title">
            <el-input v-model="searchForm.title" clearable placeholder="关键词搜索" style="width: 200px" />
          </el-form-item>
          <el-form-item label="题型" prop="type">
            <el-select v-model="searchForm.type" clearable placeholder="全部题型" style="width: 120px">
              <el-option v-for="t in questionTypes" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="searchForm.difficulty" clearable placeholder="全部难度" style="width: 110px">
              <el-option label="简单" value="简单" />
              <el-option label="中等" value="中等" />
              <el-option label="困难" value="困难" />
            </el-select>
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-input v-model="searchForm.category" clearable placeholder="知识点分类" style="width: 140px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
          </el-form-item>
        </el-form>
        <el-space>
          <el-button type="primary" :icon="Plus" @click="add">新增题目</el-button>
          <el-button type="success" :icon="MagicStick" @click="openAiDialog">AI生成题目</el-button>
          <el-button type="danger" :icon="Delete" @click="batchDelete(null)" :disabled="selectionRows.length <= 0">
            批量删除
          </el-button>
        </el-space>
      </el-card>

      <el-card>
        <el-table ref="tableRef" :data="listData" style="width: 100%" border
                  @selection-change="selectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="题目内容" show-overflow-tooltip min-width="200" />
          <el-table-column prop="type" label="题型" width="80">
            <template #default="scope">
              <el-tag size="small" :type="typeTagMap[scope.row.type]">{{ scope.row.type }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="difficulty" label="难度" width="80">
            <template #default="scope">
              <el-tag size="small" :type="difficultyTagMap[scope.row.difficulty]">{{ scope.row.difficulty }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="category" label="知识点" width="120" show-overflow-tooltip />
          <el-table-column prop="score" label="分值" width="70" />
          <el-table-column prop="answer" label="正确答案" width="100" show-overflow-tooltip />
          <el-table-column fixed="right" label="操作" width="190">
            <template #default="scope">
              <div class="op-grid">
                <el-button :icon="Edit" @click="edit(scope.row)">编辑</el-button>
                <el-button :icon="Delete" type="danger" @click="deleteOne(scope.row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 16px">
          <el-pagination @current-change="currentChange" @size-change="sizeChange"
                         :page-size="pageInfo.pageSize" :current-page="pageInfo.pageNum"
                         background layout="total, sizes, prev, pager, next"
                         :total="pageInfo.total" />
        </div>
      </el-card>
    </el-space>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogOpen" v-if="dialogOpen" :title="formData.id ? '编辑题目' : '新增题目'" width="760px">
      <el-form ref="formRef" :model="formData" label-width="90px">
        <el-form-item label="题型" prop="type" :rules="[{required:true,message:'请选择题型',trigger:'change'}]">
          <el-radio-group v-model="formData.type" @change="handleTypeChange">
            <el-radio v-for="t in questionTypes" :key="t" :label="t">{{ t }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="题目内容" prop="title" :rules="[{required:true,message:'不能为空',trigger:'blur'}]">
          <el-input v-model="formData.title" type="textarea" :rows="3" placeholder="请输入题目内容" />
        </el-form-item>
        <!-- 选项（单选/多选） -->
        <template v-if="formData.type === '单选' || formData.type === '多选'">
          <el-form-item label="选项" prop="options" :rules="[{required:true,message:'请添加选项',trigger:'change'}]">
            <div style="width: 100%">
              <div v-for="(opt, idx) in optionList" :key="idx" style="display:flex;align-items:center;gap:8px;margin-bottom:8px">
                <el-tag>{{ String.fromCharCode(65 + idx) }}</el-tag>
                <el-input v-model="optionList[idx]" placeholder="请输入选项内容" style="flex:1" />
                <el-button :icon="Close" circle size="small" @click="removeOption(idx)" />
              </div>
              <el-button :icon="Plus" type="dashed" @click="addOption" v-if="optionList.length < 6">
                添加选项
              </el-button>
            </div>
          </el-form-item>
          <el-form-item label="正确答案" prop="answer" :rules="[{required:true,message:'请选择正确答案',trigger:'change'}]">
            <el-checkbox-group v-model="answerList" v-if="formData.type === '多选'">
              <el-checkbox v-for="(_, idx) in optionList" :key="idx" :label="String.fromCharCode(65 + idx)">
                {{ String.fromCharCode(65 + idx) }}
              </el-checkbox>
            </el-checkbox-group>
            <el-radio-group v-model="formData.answer" v-else>
              <el-radio v-for="(_, idx) in optionList" :key="idx" :label="String.fromCharCode(65 + idx)">
                {{ String.fromCharCode(65 + idx) }}
              </el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <!-- 判断题 -->
        <template v-if="formData.type === '判断'">
          <el-form-item label="正确答案" prop="answer" :rules="[{required:true,message:'请选择',trigger:'change'}]">
            <el-radio-group v-model="formData.answer">
              <el-radio label="A">正确（A）</el-radio>
              <el-radio label="B">错误（B）</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <!-- 简答题 -->
        <el-form-item v-if="formData.type === '图片'" label="图卡线索" prop="imageText" :rules="[{required:true,message:'请输入图卡线索',trigger:'blur'}]">
          <el-input v-model="formData.imageText" type="textarea" maxlength="500" />
        </el-form-item>
        <template v-if="['简答', '填空', '图片', '主观', '解答'].includes(formData.type)">
          <el-form-item label="参考答案" prop="answer" :rules="[{required:true,message:'不能为空',trigger:'blur'}]">
            <el-input v-model="formData.answer" type="textarea" :rows="3" placeholder="请输入参考答案" />
          </el-form-item>
        </template>
        <el-form-item label="题目解析" prop="analysis">
          <el-input v-model="formData.analysis" type="textarea" :rows="2" placeholder="可选：填写解析" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="难度" prop="difficulty">
              <el-select v-model="formData.difficulty" style="width:100%">
                <el-option label="简单" value="简单" />
                <el-option label="中等" value="中等" />
                <el-option label="困难" value="困难" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="知识点" prop="category">
              <el-input v-model="formData.category" placeholder="如：Java基础" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="分值" prop="score">
              <el-input-number v-model="formData.score" :min="1" :max="100" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" :icon="Check" @click="submit">提交</el-button>
        <el-button :icon="Close" @click="dialogOpen = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- AI 生成题目对话框 -->
    <el-dialog v-model="aiDialogOpen" title="🤖 AI智能生成题目" width="760px" :close-on-click-modal="false">
      <!-- Step 1: 参数配置 -->
      <div v-if="aiStep === 1">
        <el-alert type="info" :closable="false" style="margin-bottom:20px">
          <template #title>
            基于 DeepSeek 大模型，根据知识点自动生成高质量题目，可预览后选择性保存至题库
          </template>
        </el-alert>
        <el-form :model="aiForm" label-width="90px">
          <el-form-item label="知识点/主题" required>
            <el-input v-model="aiForm.topic" placeholder="如：Java面向对象、Python基础语法、线性代数..." clearable />
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="题型">
                <el-select v-model="aiForm.type" style="width:100%">
                  <el-option v-for="t in ['单选','多选','判断','简答']" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="难度">
                <el-select v-model="aiForm.difficulty" style="width:100%">
                  <el-option label="简单" value="简单" />
                  <el-option label="中等" value="中等" />
                  <el-option label="困难" value="困难" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="生成数量">
                <el-input-number v-model="aiForm.count" :min="1" :max="20" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>

      <!-- Step 2: 预览 -->
      <div v-else>
        <el-alert type="success" :closable="false" style="margin-bottom:16px">
          <template #title>AI 已生成 {{ aiPreviewList.length }} 道题目，请勾选需要保存的题目</template>
        </el-alert>
        <div style="max-height:440px;overflow-y:auto;padding-right:4px">
          <div v-for="(q, idx) in aiPreviewList" :key="idx" class="ai-preview-item">
            <!-- 顶部：勾选框 + 标签 -->
            <div class="ai-item-header">
              <el-checkbox
                :model-value="aiSelected.includes(idx)"
                @change="val => { val ? aiSelected.push(idx) : aiSelected.splice(aiSelected.indexOf(idx),1) }"
              />
              <el-tag size="small" :type="typeTagMap[q.type]">{{ q.type }}</el-tag>
              <el-tag size="small" :type="difficultyTagMap[q.difficulty]">{{ q.difficulty }}</el-tag>
              <el-tag size="small" type="info">{{ q.category }}</el-tag>
              <el-tag size="small" type="warning">{{ q.score }}分</el-tag>
            </div>
            <!-- 题目 -->
            <div class="ai-item-title">{{ idx + 1 }}. {{ q.title }}</div>
            <!-- 选项（每个独占一行） -->
            <div v-if="q.options" class="ai-item-options">
              <div v-for="(opt, oi) in parseOpts(q.options)" :key="oi" class="ai-option-line">
                <span class="ai-opt-letter">{{ String.fromCharCode(65 + oi) }}.</span>{{ opt }}
              </div>
            </div>
            <!-- 答案 + 解析 -->
            <div class="ai-item-answer">✅ 答案：{{ q.answer }}</div>
            <div v-if="q.analysis" class="ai-item-analysis">💡 解析：{{ q.analysis }}</div>
          </div>
        </div>
      </div>

      <template #footer>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <div>
            <el-button v-if="aiStep===2" @click="aiStep=1;aiSelected=[]">重新生成</el-button>
          </div>
          <div style="display:flex;gap:8px">
            <el-button @click="aiDialogOpen=false">取消</el-button>
            <el-button v-if="aiStep===1" type="primary" :icon="MagicStick" :loading="aiLoading" @click="doAiGenerate">
              开始生成
            </el-button>
            <template v-else>
              <el-button type="primary" :icon="Download" :loading="aiLoading" @click="saveAiQuestions(false)">
                保存已选({{ aiSelected.length }})
              </el-button>
              <el-button type="success" :loading="aiLoading" @click="saveAiQuestions(true)">全部保存</el-button>
            </template>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import request from '@/utils/http.js'
import { Check, Close, Delete, Edit, Refresh, Plus, Search, MagicStick, Download } from '@element-plus/icons-vue'
import { ref, toRaw, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const questionTypes = ['单选', '多选', '判断', '填空', '图片', '简答', '主观', '解答']
const typeTagMap = { '单选': '', '多选': 'success', '判断': 'warning', '简答': 'info' }
const difficultyTagMap = { '简单': 'success', '中等': 'warning', '困难': 'danger' }

const searchFormRef = ref()
const tableRef = ref()
const listData = ref([])
const pageInfo = ref({ pageNum: 1, pageSize: 10, total: 0 })
const searchForm = ref({})

getPageList()

function getPageList() {
  request.get('/question/page', { params: Object.assign(toRaw(searchForm.value), toRaw(pageInfo.value)) }).then(res => {
    if (!res) return
    listData.value = res.data.list
    pageInfo.value.total = res.data.total
  })
}

function currentChange(e) { pageInfo.value.pageNum = e; getPageList() }
function sizeChange(e) { pageInfo.value.pageSize = e; getPageList() }
function search() { pageInfo.value.pageNum = 1; getPageList() }
function resetSearch() { searchFormRef.value.resetFields(); getPageList() }

const dialogOpen = ref(false)
const formData = ref({})
const formRef = ref()
const optionList = ref(['', ''])
const answerList = ref([])

function add() {
  dialogOpen.value = true
  formData.value = { type: '单选', difficulty: '中等', score: 5 }
  optionList.value = ['', '']
  answerList.value = []
}

function edit(row) {
  dialogOpen.value = true
  formData.value = Object.assign({}, row)
  if (row.options) {
    try { optionList.value = JSON.parse(row.options) } catch { optionList.value = ['', ''] }
  } else {
    optionList.value = ['', '']
  }
  if (row.type === '多选' && row.answer) {
    answerList.value = row.answer.split('')
  } else {
    answerList.value = []
  }
}

function handleTypeChange() {
  if (formData.value.type !== '图片') formData.value.imageText = ''
  formData.value.answer = ''
  answerList.value = []
  if (formData.value.type === '单选' || formData.value.type === '多选') {
    optionList.value = ['', '']
  }
}

function addOption() { optionList.value.push('') }
function removeOption(idx) {
  if (optionList.value.length > 2) optionList.value.splice(idx, 1)
}

function submit() {
  formRef.value.validate((valid) => {
    if (!valid) { ElMessage({ message: '请填写必填项', type: 'warning' }); return }
    const data = Object.assign({}, toRaw(formData.value))
    if (data.type === '单选' || data.type === '多选') {
      data.options = JSON.stringify(optionList.value)
      if (data.type === '多选') data.answer = answerList.value.join('')
    } else {
      data.options = null
    }
    const api = data.id ? request.put('/question/update', data) : request.post('/question/add', data)
    api.then(res => {
      if (!res) return
      dialogOpen.value = false
      ElMessage({ message: '操作成功', type: 'success' })
      getPageList()
    })
  })
}

const selectionRows = ref([])
function selectionChange(rows) { selectionRows.value = rows }
function deleteOne(row) { batchDelete([row]) }

function batchDelete(rows) {
  if (!rows) rows = selectionRows.value
  const ids = rows.map(r => r.id)
  ElMessageBox.confirm(`确定删除ID为[${ids}]的题目吗?`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => {
    request.delete('/question/delBatch', { data: ids }).then(res => {
      if (!res) return
      ElMessage({ message: '删除成功', type: 'success' })
      getPageList()
    })
  }).catch(() => { tableRef.value.clearSelection() })
}

// ============ AI 生成题目 ============
const aiDialogOpen = ref(false)
const aiLoading = ref(false)
const aiForm = ref({ topic: '', type: '单选', difficulty: '中等', count: 5 })
const aiPreviewList = ref([])
const aiStep = ref(1) // 1=填写参数  2=预览结果

function openAiDialog() {
  aiDialogOpen.value = true
  aiStep.value = 1
  aiPreviewList.value = []
  aiForm.value = { topic: '', type: '单选', difficulty: '中等', count: 5 }
}

function doAiGenerate() {
  if (!aiForm.value.topic) { ElMessage({ message: '请输入知识点/主题', type: 'warning' }); return }
  aiLoading.value = true
  request.post('/ai/generateQuestions', aiForm.value).then(res => {
    if (!res || !res.data) return
    aiPreviewList.value = res.data
    aiStep.value = 2
  }).finally(() => { aiLoading.value = false })
}

function saveAiQuestions(all) {
  // 保存选中的或全部题目
  const toSave = all ? aiPreviewList.value : aiPreviewList.value.filter((_, i) => aiSelected.value.includes(i))
  if (!toSave.length) { ElMessage({ message: '请至少选择一道题目', type: 'warning' }); return }
  aiLoading.value = true
  // 逐个保存
  Promise.all(toSave.map(q => request.post('/question/add', q))).then(() => {
    ElMessage({ message: `成功保存 ${toSave.length} 道题目到题库`, type: 'success' })
    aiDialogOpen.value = false
    getPageList()
  }).finally(() => { aiLoading.value = false })
}

const aiSelected = ref([])

function parseOpts(optStr) {
  try { return JSON.parse(optStr) } catch { return [] }
}
</script>

<style scoped>
.op-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
}
.op-grid :deep(.el-button) {
  width: 100%;
  box-sizing: border-box;
  margin: 0;
  justify-content: center;
}

.ai-preview-item {
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  margin-bottom: 10px;
  transition: border-color 0.2s, background 0.2s;
}
.ai-preview-item:hover {
  border-color: #1976d2;
  background: #f8faff;
}

.ai-item-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.ai-item-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a1a2e;
  line-height: 1.6;
  margin-bottom: 8px;
}

.ai-item-options {
  margin-bottom: 8px;
  padding-left: 4px;
}

.ai-option-line {
  font-size: 13px;
  color: #4b5563;
  padding: 2px 0;
  display: flex;
  gap: 6px;
  line-height: 1.5;
}

.ai-opt-letter {
  color: #1976d2;
  font-weight: 700;
  flex-shrink: 0;
  width: 18px;
}

.ai-item-answer {
  font-size: 13px;
  color: #388e3c;
  font-weight: 500;
  padding: 4px 8px;
  background: #f0fdf4;
  border-radius: 4px;
  margin-bottom: 4px;
}

.ai-item-analysis {
  font-size: 12px;
  color: #6b7280;
  padding: 4px 8px;
  background: #f9fafb;
  border-radius: 4px;
  line-height: 1.6;
}
</style>
