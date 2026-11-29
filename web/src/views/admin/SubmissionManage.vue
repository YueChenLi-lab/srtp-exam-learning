<template>
  <div>
    <el-space direction="vertical" alignment="left" style="width: 100%">
      <el-card>
        <el-form ref="searchFormRef" :model="searchForm" inline>
          <el-form-item label="考试名称" prop="examName">
            <el-input v-model="searchForm.examName" clearable placeholder="考试名称" style="width: 180px" />
          </el-form-item>
          <el-form-item label="学生姓名" prop="studentName">
            <el-input v-model="searchForm.studentName" clearable placeholder="学生姓名" style="width: 150px" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="searchForm.status" clearable placeholder="全部" style="width: 120px">
              <el-option label="进行中" value="进行中" />
              <el-option label="已提交" value="已提交" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
          </el-form-item>
        </el-form>
        <el-space>
          <el-button type="danger" :icon="Delete" @click="batchDelete(null)" :disabled="selectionRows.length <= 0">
            批量删除
          </el-button>
        </el-space>
      </el-card>

      <el-card>
        <el-table ref="tableRef" :data="listData" style="width: 100%" border @selection-change="selectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="examName" label="考试名称" min-width="160" show-overflow-tooltip />
          <el-table-column prop="studentName" label="学生姓名" width="120" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="score" label="得分" width="80">
            <template #default="scope">
              <span v-if="scope.row.score !== null" :class="scoreClass(scope.row)">{{ scope.row.score }}</span>
              <span v-else style="color:#9ca3af">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag size="small" :type="scope.row.status === '已提交' ? 'success' : 'warning'">
                {{ scope.row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="startTime" label="开始时间" width="160" />
          <el-table-column prop="submitTime" label="提交时间" width="160" />
          <el-table-column fixed="right" label="操作" width="210">
            <template #default="scope">
              <div class="op-grid">
                <el-button :icon="View" @click="viewDetail(scope.row)">查看</el-button>
                <el-button :icon="MagicStick" type="success"
                           @click="openAiGrade(scope.row)"
                           v-if="scope.row.status === '已提交'">AI批改</el-button>
                <span v-else />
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

    <!-- AI 批改对话框 -->
    <el-dialog v-model="aiGradeOpen" v-if="aiGradeOpen" title="🤖 AI智能批改" width="680px" :close-on-click-modal="false">
      <div v-if="aiGradeLoading" style="text-align:center;padding:40px 0">
        <el-icon class="is-loading" style="font-size:40px;color:#1976d2"><Loading /></el-icon>
        <p style="margin-top:16px;color:#6b7280">AI正在批改中，请稍候...</p>
      </div>
      <div v-else-if="aiGradeResult">
        <el-alert type="success" :closable="false" style="margin-bottom:16px">
          <template #title>
            批改完成 · AI建议总分：<b style="font-size:18px;color:#1976d2">{{ confirmedScore }}</b> 分
            <span style="font-size:13px;color:#6b7280;margin-left:8px">（客观题得分 + 简答题AI评分）</span>
          </template>
        </el-alert>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="AI评语">{{ aiGradeResult.feedback }}</el-descriptions-item>
          <el-descriptions-item label="改进建议">{{ aiGradeResult.suggestions }}</el-descriptions-item>
          <el-descriptions-item label="得分点">
            <el-tag v-for="(p, i) in (aiGradeResult.keyPoints || [])" :key="i" style="margin:2px">{{ p }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <div style="margin-top:16px;display:flex;align-items:center;gap:12px">
          <span style="color:#374151;font-weight:500">确认得分：</span>
          <el-input-number v-model="confirmedScore" :min="0" :max="9999" />
          <span style="color:#9ca3af;font-size:13px">（可修改AI建议分数）</span>
        </div>
      </div>
      <div v-else style="padding:20px 0">
        <el-alert type="info" :closable="false">
          <template #title>将对本次提交记录中的<b>简答题</b>进行AI智能批改，自动计算得分</template>
        </el-alert>
        <div style="margin-top:20px;color:#374151;font-size:14px">
          <p>考试：<b>{{ currentGradeRow?.examName }}</b></p>
          <p>学生：<b>{{ currentGradeRow?.studentName }}</b></p>
          <p>当前得分：<b>{{ currentGradeRow?.score ?? '未评分' }}</b></p>
        </div>
      </div>
      <template #footer>
        <el-button @click="aiGradeOpen=false">取消</el-button>
        <el-button v-if="!aiGradeResult && !aiGradeLoading" type="primary" :icon="MagicStick" @click="doAiGrade">开始批改</el-button>
        <el-button v-if="aiGradeResult" type="primary" @click="confirmGrade">确认并保存得分</el-button>
      </template>
    </el-dialog>

    <!-- 答案详情 -->
    <el-dialog v-model="detailOpen" v-if="detailOpen" title="答案详情" width="780px">
      <div v-if="detailRow">
        <!-- 基本信息 -->
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="考试名称">{{ detailRow.examName }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ detailRow.studentName }}（{{ detailRow.studentNo }}）</el-descriptions-item>
          <el-descriptions-item label="得分">
            <span :class="scoreClass(detailRow)" style="font-size:16px;font-weight:700">{{ detailRow.score ?? '未批改' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="detailRow.status === '已提交' ? 'success' : 'warning'">{{ detailRow.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="提交时间" :span="2">{{ detailRow.submitTime || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 题目作答详情 -->
        <div style="margin-top:20px">
          <div style="font-weight:700;font-size:15px;color:#1a1a2e;margin-bottom:12px">📝 作答详情</div>
          <div v-if="detailLoading" style="text-align:center;padding:30px">
            <el-icon class="is-loading" style="font-size:28px;color:#1976d2"><Loading /></el-icon>
            <p style="color:#9ca3af;margin-top:8px;font-size:13px">加载题目中...</p>
          </div>
          <el-empty v-else-if="!detailQuestions.length" description="暂无题目数据" :image-size="60" />
          <div v-else style="max-height:420px;overflow-y:auto;padding-right:4px">
            <div v-for="(q, idx) in detailQuestions" :key="q.id" class="detail-q-item">
              <!-- 题头 -->
              <div class="detail-q-header">
                <span class="detail-q-num">{{ idx + 1 }}</span>
                <el-tag size="small" :type="typeTagMap[q.type]">{{ q.type }}</el-tag>
                <span style="font-size:13px;color:#6b7280">{{ q.score }}分</span>
                <el-tag size="small" :type="getAnswerResult(q)" style="margin-left:auto">
                  {{ getAnswerResult(q) === 'success' ? '✓ 正确' : getAnswerResult(q) === 'danger' ? '✗ 错误' : '待批改' }}
                </el-tag>
              </div>
              <!-- 题目内容 -->
              <div class="detail-q-title">{{ q.title }}</div>
              <QuestionDiagram :text="q.imageText" />
              <!-- 选项 -->
              <div v-if="q.options" class="detail-q-options">
                <div v-for="(opt, oi) in parseOpts(q.options)" :key="oi"
                     class="detail-option-line"
                     :class="{
                       'opt-correct': String.fromCharCode(65+oi) === q.answer || q.answer?.includes(String.fromCharCode(65+oi)),
                       'opt-student': getStudentAnswer(q.id)?.includes(String.fromCharCode(65+oi)) && !(String.fromCharCode(65+oi) === q.answer || q.answer?.includes(String.fromCharCode(65+oi)))
                     }">
                  <span class="opt-letter">{{ String.fromCharCode(65+oi) }}.</span>{{ opt }}
                  <span v-if="String.fromCharCode(65+oi) === q.answer || q.answer?.includes(String.fromCharCode(65+oi))"
                        style="margin-left:6px;color:#388e3c;font-size:12px">✓正确答案</span>
                </div>
              </div>
              <!-- 答案对比行 -->
              <div class="detail-answer-row">
                <div class="detail-answer-cell student">
                  <span class="answer-label">学生答案：</span>
                  <span class="answer-val">{{ getStudentAnswer(q.id) || '未作答' }}</span>
                </div>
                <div class="detail-answer-cell correct">
                  <span class="answer-label">正确答案：</span>
                  <span class="answer-val">{{ isSubjective(q) ? '（见参考答案）' : q.answer }}</span>
                </div>
              </div>
              <!-- 简答题参考答案 -->
              <div v-if="isSubjective(q)" class="detail-essay-ref">
                <div style="font-size:12px;color:#6b7280;margin-bottom:4px">参考答案：</div>
                <div style="font-size:13px;color:#374151;line-height:1.6">{{ q.answer }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { answerMatches, isSubjective } from '@/utils/grading.js'
import QuestionDiagram from '@/components/QuestionDiagram.vue'
import request from '@/utils/http.js'
import { Delete, Refresh, Search, View, MagicStick, Loading } from '@element-plus/icons-vue'
import { ref, toRaw } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const searchFormRef = ref()
const tableRef = ref()
const listData = ref([])
const pageInfo = ref({ pageNum: 1, pageSize: 10, total: 0 })
const searchForm = ref({})

getPageList()

function getPageList() {
  request.get('/submission/page', { params: Object.assign(toRaw(searchForm.value), toRaw(pageInfo.value)) }).then(res => {
    if (!res) return
    listData.value = res.data.list
    pageInfo.value.total = res.data.total
  })
}

function currentChange(e) { pageInfo.value.pageNum = e; getPageList() }
function sizeChange(e) { pageInfo.value.pageSize = e; getPageList() }
function search() { pageInfo.value.pageNum = 1; getPageList() }
function resetSearch() { searchFormRef.value.resetFields(); getPageList() }

const selectionRows = ref([])
function selectionChange(rows) { selectionRows.value = rows }
function deleteOne(row) { batchDelete([row]) }

function batchDelete(rows) {
  if (!rows) rows = selectionRows.value
  const ids = rows.map(r => r.id)
  ElMessageBox.confirm(`确定删除ID为[${ids}]的记录吗?`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => {
    request.delete('/submission/delBatch', { data: ids }).then(res => {
      if (!res) return
      ElMessage({ message: '删除成功', type: 'success' })
      getPageList()
    })
  }).catch(() => { tableRef.value.clearSelection() })
}

function scoreClass(row) {
  if (row.score === null || row.score === undefined) return ''
  return row.score >= 60 ? 'score-pass' : 'score-fail'
}

const detailOpen = ref(false)
const detailRow = ref(null)
const detailQuestions = ref([])
const detailAnswers = ref({})
const detailLoading = ref(false)

const typeTagMap = { '单选': '', '多选': 'success', '判断': 'warning', '简答': 'info' }

async function viewDetail(row) {
  detailRow.value = row
  detailQuestions.value = []
  detailAnswers.value = {}
  detailOpen.value = true
  detailLoading.value = true
  try {
    // 解析学生答案 JSON
    if (row.answers) {
      try { detailAnswers.value = JSON.parse(row.answers) } catch {}
    }
    // 拉取该考试的题目
    const res = await request.get('/question/byExam/' + row.examId)
    detailQuestions.value = res?.data || []
  } finally {
    detailLoading.value = false
  }
}

function getStudentAnswer(questionId) {
  return detailAnswers.value[questionId] || ''
}

function getAnswerResult(q) {
  if (isSubjective(q)) return 'info'
  const student = getStudentAnswer(q.id)
  if (!student) return 'warning'
  return answerMatches(q, student) ? 'success' : 'danger'
}

function parseOpts(optStr) {
  try { return JSON.parse(optStr) } catch { return [] }
}

// ============ AI 批改 ============
const aiGradeOpen = ref(false)
const aiGradeLoading = ref(false)
const aiGradeResult = ref(null)
const currentGradeRow = ref(null)
const confirmedScore = ref(0)

function openAiGrade(row) {
  currentGradeRow.value = row
  aiGradeResult.value = null
  confirmedScore.value = row.score || 0
  aiGradeOpen.value = true
}

async function doAiGrade() {
  const row = currentGradeRow.value
  if (!row?.answers) { ElMessage({ message: '没有可批改的答案', type: 'warning' }); return }

  aiGradeLoading.value = true
  try {
    const qRes = await request.get('/question/byExam/' + row.examId)
    const questions = qRes?.data || []
    const essayQuestions = questions.filter(q => isSubjective(q))

    if (!essayQuestions.length) {
      ElMessage({ message: '该考试没有简答题，无需AI批改', type: 'info' })
      aiGradeOpen.value = false
      return
    }

    const answers = JSON.parse(row.answers)

    // 计算客观题得分（不含简答题）
    const objectiveScore = questions
      .filter(q => !isSubjective(q))
      .reduce((sum, q) => {
        const studentAns = String(answers[q.id] || answers[String(q.id)] || '')
        return sum + (answerMatches(q, studentAns) ? (q.score ?? 5) : 0)
      }, 0)

    // 批改所有简答题，空答案直接给 0 分
    let essayTotalScore = 0
    let lastResult = null
    for (const essayQ of essayQuestions) {
      const studentAns = String(answers[essayQ.id] || answers[String(essayQ.id)] || '').trim()
      if (!studentAns) {
        // 未作答，直接给 0
        lastResult = {
          score: 0,
          feedback: '该简答题未作答，得0分。',
          suggestions: '建议完整作答每道题目。',
          keyPoints: []
        }
        continue
      }
      const res = await request.post('/ai/gradeEssay', {
        question: essayQ.title,
        standardAnswer: essayQ.answer,
        studentAnswer: studentAns,
        maxScore: essayQ.score || 20
      })
      if (res && res.data) {
        essayTotalScore += res.data.score || 0
        lastResult = res.data
      }
    }

    aiGradeResult.value = lastResult
    // 总分 = 客观题分 + 简答题AI分
    confirmedScore.value = objectiveScore + essayTotalScore
  } catch (e) {
    ElMessage({ message: 'AI批改失败：' + e.message, type: 'error' })
  } finally {
    aiGradeLoading.value = false
  }
}

async function confirmGrade() {
  // 更新提交记录的得分
  await request.post('/submission/submit/' + currentGradeRow.value.id, {
    answers: currentGradeRow.value.answers,
    score: confirmedScore.value
  })
  ElMessage({ message: '得分已保存', type: 'success' })
  aiGradeOpen.value = false
  getPageList()
}
</script>

<style scoped>
.op-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
}

/* 强制 grid 内所有按钮撑满格子宽度 */
.op-grid :deep(.el-button) {
  width: 100%;
  box-sizing: border-box;
  margin: 0;
  justify-content: center;
}

.score-pass { color: #388e3c; font-weight: 700; }
.score-fail { color: #d32f2f; font-weight: 700; }

.detail-q-item {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 14px 16px;
  margin-bottom: 12px;
}

.detail-q-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.detail-q-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #1976d2;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.detail-q-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a1a2e;
  line-height: 1.6;
  margin-bottom: 10px;
}

.detail-q-options {
  margin-bottom: 10px;
  padding-left: 4px;
}

.detail-option-line {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 13px;
  color: #4b5563;
  padding: 4px 8px;
  border-radius: 4px;
  margin-bottom: 3px;
  line-height: 1.5;
}

.detail-option-line.opt-correct {
  background: #f0fdf4;
  color: #166534;
  font-weight: 500;
}

.detail-option-line.opt-student {
  background: #fef2f2;
  color: #991b1b;
}

.opt-letter {
  color: #1976d2;
  font-weight: 700;
  flex-shrink: 0;
  width: 18px;
}

.detail-answer-row {
  display: flex;
  gap: 12px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #e5e7eb;
}

.detail-answer-cell {
  flex: 1;
  font-size: 13px;
  padding: 6px 10px;
  border-radius: 6px;
}

.detail-answer-cell.student {
  background: #fffbeb;
  color: #92400e;
}

.detail-answer-cell.correct {
  background: #f0fdf4;
  color: #166534;
}

.answer-label {
  font-weight: 600;
  margin-right: 4px;
}

.answer-val {
  font-family: monospace;
  font-size: 14px;
}

.detail-essay-ref {
  margin-top: 8px;
  padding: 8px 10px;
  background: #f9fafb;
  border-radius: 6px;
  border-left: 3px solid #9ca3af;
}
</style>
