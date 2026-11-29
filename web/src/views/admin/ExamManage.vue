<template>
  <div>
    <el-space direction="vertical" alignment="left" style="width: 100%">
      <el-card>
        <el-form ref="searchFormRef" :model="searchForm" inline>
          <el-form-item label="考试名称" prop="name">
            <el-input v-model="searchForm.name" clearable placeholder="请输入考试名称" style="width: 200px" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="searchForm.status" clearable placeholder="全部状态" style="width: 130px">
              <el-option label="未发布" value="未发布" />
              <el-option label="进行中" value="进行中" />
              <el-option label="已结束" value="已结束" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
          </el-form-item>
        </el-form>
        <el-space>
          <el-button type="primary" :icon="Plus" @click="add">新增考试</el-button>
          <el-button type="danger" :icon="Delete" @click="batchDelete(null)" :disabled="selectionRows.length <= 0">
            批量删除
          </el-button>
        </el-space>
      </el-card>

      <el-card>
        <el-table ref="tableRef" :data="listData" style="width: 100%" border @selection-change="selectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="name" label="考试名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
          <el-table-column prop="duration" label="时长(分)" width="100" />
          <el-table-column prop="totalScore" label="总分" width="80" />
          <el-table-column prop="passScore" label="及格分" width="80" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag size="small" :type="statusTagMap[scope.row.status]">{{ scope.row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="startTime" label="开始时间" width="160" />
          <el-table-column prop="endTime" label="结束时间" width="160" />
          <el-table-column fixed="right" label="题目设置" width="120">
            <template #default="scope">
              <el-button type="success" :icon="Setting" @click="openSetQuestions(scope.row)" style="width:100%">配置题目</el-button>
            </template>
          </el-table-column>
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
                         background layout="total, sizes, prev, pager, next" :total="pageInfo.total" />
        </div>
      </el-card>
    </el-space>

    <!-- 新增/编辑考试 -->
    <el-dialog v-model="dialogOpen" v-if="dialogOpen" :title="formData.id ? '编辑考试' : '新增考试'" width="700px">
      <el-form ref="formRef" :model="formData" label-width="90px" inline>
        <el-form-item label="考试名称" prop="name" style="width:100%"
                      :rules="[{required:true,message:'不能为空',trigger:'blur'}]">
          <el-input v-model="formData.name" placeholder="请输入考试名称" style="width:100%" />
        </el-form-item>
        <el-form-item label="描述" prop="description" style="width:100%">
          <el-input v-model="formData.description" type="textarea" :rows="2" placeholder="考试描述（可选）" style="width:100%" />
        </el-form-item>
        <el-form-item label="时长(分)" prop="duration">
          <el-input-number v-model="formData.duration" :min="1" :max="600" />
        </el-form-item>
        <el-form-item label="总分" prop="totalScore">
          <el-input-number v-model="formData.totalScore" :min="1" :max="1000" />
        </el-form-item>
        <el-form-item label="及格分" prop="passScore">
          <el-input-number v-model="formData.passScore" :min="0" :max="1000" />
        </el-form-item>
        <el-form-item label="状态" prop="status" :rules="[{required:true,message:'请选择状态',trigger:'change'}]">
          <el-radio-group v-model="formData.status">
            <el-radio label="未发布" />
            <el-radio label="进行中" />
            <el-radio label="已结束" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime" style="width:100%">
          <el-date-picker v-model="formData.startTime" type="datetime" placeholder="选择开始时间"
                          format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime" style="width:100%">
          <el-date-picker v-model="formData.endTime" type="datetime" placeholder="选择结束时间"
                          format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :icon="Check" @click="submit">提交</el-button>
        <el-button :icon="Close" @click="dialogOpen = false">取消</el-button>
      </template>
    </el-dialog>

      <!-- 配置题目 -->
    <el-dialog v-model="questionDialogOpen" v-if="questionDialogOpen" title="配置考试题目" width="920px">
      <div style="display:flex;gap:16px;height:520px">
        <!-- 左侧: 题库 -->
        <div style="flex:1;display:flex;flex-direction:column;gap:8px;overflow:hidden">
          <div style="display:flex;align-items:center;justify-content:space-between">
            <span style="font-weight:600;font-size:14px;color:#374151">题库（点击添加）</span>
            <el-button type="warning" size="small" :icon="MagicStick" @click="showRandomDialog = true">随机组卷</el-button>
          </div>
          <el-input v-model="questionSearch" placeholder="搜索题目" clearable :prefix-icon="Search" />
          <div style="flex:1;overflow-y:auto">
            <div v-for="q in filteredQuestions" :key="q.id"
                 class="question-item"
                 :class="{ selected: selectedQuestionIds.includes(q.id) }"
                 @click="toggleQuestion(q)">
              <div style="display:flex;align-items:flex-start;gap:8px">
                <el-tag size="small" :type="typeTagMap[q.type]">{{ q.type }}</el-tag>
                <span style="flex:1;font-size:13px">{{ q.title }}</span>
                <el-icon v-if="selectedQuestionIds.includes(q.id)" style="color:#1976d2;flex-shrink:0"><Check /></el-icon>
              </div>
              <div style="font-size:12px;color:#9ca3af;margin-top:4px">
                {{ q.category }} · {{ q.difficulty }} · {{ q.score }}分
              </div>
            </div>
          </div>
        </div>
        <!-- 右侧: 已选 -->
        <div style="width:320px;display:flex;flex-direction:column;gap:8px;overflow:hidden">
          <div style="font-weight:600;font-size:14px;color:#374151">已选题目（{{ selectedQuestionIds.length }}题）</div>
          <div style="flex:1;overflow-y:auto">
            <div v-for="(id, idx) in selectedQuestionIds" :key="id" class="selected-item">
              <span style="color:#9ca3af;font-size:12px;min-width:20px">{{ idx + 1 }}.</span>
              <span style="flex:1;font-size:13px">{{ getQuestionTitle(id) }}</span>
              <el-button :icon="Close" circle size="small" type="danger" plain @click="removeSelected(id)" />
            </div>
            <el-empty v-if="selectedQuestionIds.length === 0" description="暂未选择题目" :image-size="60" />
          </div>
          <div style="padding:8px 0;font-size:13px;color:#6b7280;border-top:1px solid #e5e7eb">
            总分：{{ calcTotalScore }}分
          </div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" :icon="Check" @click="saveQuestions">保存配置</el-button>
        <el-button :icon="Close" @click="questionDialogOpen = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 随机组卷对话框 -->
    <el-dialog v-model="showRandomDialog" title="随机组卷" width="480px" append-to-body>
      <el-form :model="randomForm" label-width="100px">
        <el-form-item label="题型筛选">
          <el-select v-model="randomForm.type" clearable placeholder="全部题型" style="width:100%">
            <el-option label="单选" value="单选" />
            <el-option label="多选" value="多选" />
            <el-option label="判断" value="判断" />
            <el-option label="简答" value="简答" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度筛选">
          <el-select v-model="randomForm.difficulty" clearable placeholder="全部难度" style="width:100%">
            <el-option label="简单" value="简单" />
            <el-option label="中等" value="中等" />
            <el-option label="困难" value="困难" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="randomForm.category" placeholder="输入知识点分类（可选）" />
        </el-form-item>
        <el-form-item label="抽取数量">
          <el-input-number v-model="randomForm.count" :min="1" :max="50" style="width:100%" />
        </el-form-item>
        <el-form-item label="添加方式">
          <el-radio-group v-model="randomForm.mode">
            <el-radio label="replace">替换当前已选</el-radio>
            <el-radio label="append">追加到已选</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :icon="MagicStick" @click="doRandom">开始随机抽取</el-button>
        <el-button @click="showRandomDialog = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import request from '@/utils/http.js'
import { Check, Close, Delete, Edit, Refresh, Plus, Search, Setting, MagicStick } from '@element-plus/icons-vue'
import { ref, toRaw, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const statusTagMap = { '未发布': 'info', '进行中': 'success', '已结束': 'danger' }
const typeTagMap = { '单选': '', '多选': 'success', '判断': 'warning', '简答': 'info' }

const searchFormRef = ref()
const tableRef = ref()
const listData = ref([])
const pageInfo = ref({ pageNum: 1, pageSize: 10, total: 0 })
const searchForm = ref({})

getPageList()

function getPageList() {
  request.get('/exam/page', { params: Object.assign(toRaw(searchForm.value), toRaw(pageInfo.value)) }).then(res => {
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

function add() {
  dialogOpen.value = true
  formData.value = { status: '未发布', duration: 120, totalScore: 100, passScore: 60 }
}

function edit(row) {
  dialogOpen.value = true
  formData.value = Object.assign({}, row)
}

function submit() {
  formRef.value.validate((valid) => {
    if (!valid) { ElMessage({ message: '请填写必填项', type: 'warning' }); return }
    const api = formData.value.id
      ? request.put('/exam/update', formData.value)
      : request.post('/exam/add', formData.value)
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
  ElMessageBox.confirm(`确定删除ID为[${ids}]的考试吗?`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => {
    request.delete('/exam/delBatch', { data: ids }).then(res => {
      if (!res) return
      ElMessage({ message: '删除成功', type: 'success' })
      getPageList()
    })
  }).catch(() => { tableRef.value.clearSelection() })
}

// 题目配置
const questionDialogOpen = ref(false)
const allQuestions = ref([])
const selectedQuestionIds = ref([])
const currentExamId = ref(null)
const questionSearch = ref('')

// 随机组卷
const showRandomDialog = ref(false)
const randomForm = ref({ type: '', difficulty: '', category: '', count: 10, mode: 'replace' })

const filteredQuestions = computed(() => {
  if (!questionSearch.value) return allQuestions.value
  return allQuestions.value.filter(q => q.title.includes(questionSearch.value) || (q.category && q.category.includes(questionSearch.value)))
})

const calcTotalScore = computed(() => {
  return allQuestions.value.filter(q => selectedQuestionIds.value.includes(q.id)).reduce((sum, q) => sum + (q.score || 5), 0)
})

function openSetQuestions(row) {
  currentExamId.value = row.id
  questionDialogOpen.value = true
  questionSearch.value = ''
  request.get('/question/list').then(res => {
    if (res) allQuestions.value = res.data || []
  })
  request.get('/exam/questions/' + row.id).then(res => {
    if (res) selectedQuestionIds.value = (res.data || []).map(eq => eq.questionId)
  })
}

function toggleQuestion(q) {
  const idx = selectedQuestionIds.value.indexOf(q.id)
  if (idx >= 0) selectedQuestionIds.value.splice(idx, 1)
  else selectedQuestionIds.value.push(q.id)
}

function removeSelected(id) {
  const idx = selectedQuestionIds.value.indexOf(id)
  if (idx >= 0) selectedQuestionIds.value.splice(idx, 1)
}

function getQuestionTitle(id) {
  const q = allQuestions.value.find(q => q.id === id)
  return q ? (q.title.length > 30 ? q.title.substring(0, 30) + '...' : q.title) : '题目' + id
}

function saveQuestions() {
  request.post('/exam/setQuestions/' + currentExamId.value, selectedQuestionIds.value).then(res => {
    if (!res) return
    ElMessage({ message: '题目配置已保存', type: 'success' })
    questionDialogOpen.value = false
  })
}

function doRandom() {
  const params = { count: randomForm.value.count }
  if (randomForm.value.type) params.type = randomForm.value.type
  if (randomForm.value.difficulty) params.difficulty = randomForm.value.difficulty
  if (randomForm.value.category) params.category = randomForm.value.category
  request.get('/question/random', { params }).then(res => {
    if (!res || !res.data) return
    const ids = res.data.map(q => q.id)
    if (randomForm.value.mode === 'replace') {
      selectedQuestionIds.value = ids
    } else {
      const newIds = ids.filter(id => !selectedQuestionIds.value.includes(id))
      selectedQuestionIds.value.push(...newIds)
    }
    // 确保allQuestions包含随机到的题目
    res.data.forEach(q => { if (!allQuestions.value.find(aq => aq.id === q.id)) allQuestions.value.push(q) })
    showRandomDialog.value = false
    ElMessage({ message: `成功随机抽取 ${ids.length} 道题目`, type: 'success' })
  })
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

.question-item {
  padding: 10px 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.question-item:hover {
  border-color: #1976d2;
  background: #f0f7ff;
}

.question-item.selected {
  border-color: #1976d2;
  background: #e3f2fd;
}

.selected-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background: #f9fafb;
  border-radius: 6px;
  margin-bottom: 6px;
}
</style>
