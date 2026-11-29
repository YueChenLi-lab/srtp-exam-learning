<template>
  <div class="my-records-page">
    <div class="page-header">
      <h2 class="page-title">我的考试成绩</h2>
      <p class="page-sub">查看你的历次考试记录和成绩</p>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-row">
      <div class="stat-card" v-for="s in summaryStats" :key="s.label" :style="{borderTop: `4px solid ${s.color}`}">
        <div class="stat-val" :style="{color: s.color}">{{ s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
      </div>
    </div>

    <!-- 筛选 -->
    <el-card class="filter-card" shadow="never">
      <el-row :gutter="12" align="middle">
        <el-col :span="8">
          <el-input v-model="keyword" placeholder="搜索考试名称..." clearable :prefix-icon="Search" />
        </el-col>
        <el-col :span="5">
          <el-select v-model="statusFilter" placeholder="状态" clearable style="width:100%">
            <el-option label="全部" value="" />
            <el-option label="已提交" value="已提交" />
            <el-option label="进行中" value="进行中" />
          </el-select>
        </el-col>
        <el-col :span="3">
          <el-button :icon="Refresh" @click="resetFilter">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <!-- 成绩卡片 -->
    <div v-loading="loading">
      <div v-if="filteredRecords.length === 0" class="empty-wrap">
        <el-empty description="暂无考试记录" :image-size="100">
          <el-button type="primary" @click="goExams">去参加考试</el-button>
        </el-empty>
      </div>
      <div class="record-grid" v-else>
        <el-card
          v-for="record in filteredRecords"
          :key="record.id"
          class="record-card"
          shadow="hover"
          :class="{ clickable: record.status === '已提交' }"
          @click="record.status === '已提交' && viewDetail(record)"
        >
          <div class="record-header">
            <el-tag :type="record.status === '已提交' ? 'success' : 'warning'" size="small">
              {{ record.status }}
            </el-tag>
            <div class="record-date">{{ formatDate(record.submitTime || record.startTime) }}</div>
          </div>

          <div class="record-name">{{ record.examName }}</div>

          <div class="score-display" v-if="record.status === '已提交'">
            <div class="score-circle" :class="getGrade(record.score).cls">
              <span class="score-num">{{ record.score }}</span>
              <span class="score-unit">分</span>
            </div>
            <div class="score-info">
              <div class="grade-label" :class="getGrade(record.score).cls">
                {{ getGrade(record.score).label }}
              </div>
              <div class="time-info">
                <span>提交: {{ formatDate(record.submitTime) }}</span>
              </div>
            </div>
          </div>

          <div class="in-progress-tip" v-else>
            <el-icon><Loading /></el-icon>
            考试进行中，尚未提交
          </div>

          <div class="record-footer">
            <el-button
              v-if="record.status === '进行中'"
              type="primary" round size="small"
              @click.stop="continueExam(record.examId)"
            >继续作答</el-button>
            <span v-else class="view-hint">点击查看详情 →</span>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 答题详情弹窗 -->
    <el-dialog v-model="detailOpen" v-if="detailOpen" title="答题详情" width="760px" destroy-on-close>
      <div v-if="detailRecord">
        <!-- 成绩概览 -->
        <div class="detail-overview">
          <div class="overview-item">
            <div class="ov-val" :class="getGrade(detailRecord.score).cls">{{ detailRecord.score }}</div>
            <div class="ov-label">总得分</div>
          </div>
          <div class="overview-item">
            <div class="ov-val" style="color:#1976d2">{{ detailQuestions.length }}</div>
            <div class="ov-label">题目总数</div>
          </div>
          <div class="overview-item">
            <div class="ov-val" style="color:#388e3c">{{ correctCount }}</div>
            <div class="ov-label">答对题数</div>
          </div>
          <div class="overview-item">
            <div class="ov-val" style="color:#d32f2f">{{ wrongCount }}</div>
            <div class="ov-label">答错题数</div>
          </div>
          <div class="overview-item">
            <div class="ov-val" :class="getGrade(detailRecord.score).cls">
              {{ getGrade(detailRecord.score).label }}
            </div>
            <div class="ov-label">成绩等级</div>
          </div>
        </div>

        <!-- 逐题详情 -->
        <div style="margin-top:20px">
          <div style="font-weight:700;font-size:15px;color:#1a1a2e;margin-bottom:12px">📋 逐题详情</div>
          <div v-if="detailLoading" style="text-align:center;padding:40px">
            <el-icon class="is-loading" style="font-size:30px;color:#1976d2"><Loading /></el-icon>
            <p style="color:#9ca3af;margin-top:10px">加载题目中...</p>
          </div>
          <el-empty v-else-if="!detailQuestions.length" description="暂无题目数据" :image-size="60" />
          <div v-else style="max-height:480px;overflow-y:auto;padding-right:4px">
            <div v-for="(q, idx) in detailQuestions" :key="q.id"
                 class="dq-item"
                 :class="{'dq-correct': getResult(q)==='correct', 'dq-wrong': getResult(q)==='wrong', 'dq-essay': q.type==='简答'}">
              <!-- 题目头 -->
              <div class="dq-header">
                <span class="dq-num">{{ idx + 1 }}</span>
                <el-tag size="small" :type="typeTagMap[q.type]">{{ q.type }}</el-tag>
                <span class="dq-score-tag">{{ q.score }}分</span>
                <el-tag v-if="!isSubjective(q)" size="small" style="margin-left:auto"
                        :type="getResult(q)==='correct' ? 'success' : 'danger'">
                  {{ getResult(q) === 'correct' ? '✓ 答对 +' + q.score + '分' : '✗ 答错 +0分' }}
                </el-tag>
                <el-tag v-else size="small" type="info" style="margin-left:auto">简答题</el-tag>
              </div>

              <!-- 题目内容 -->
              <div class="dq-title">{{ q.title }}</div>
              <QuestionDiagram :text="q.imageText" />

              <!-- 选项（客观题） -->
              <div v-if="q.options" class="dq-options">
                <div v-for="(opt, oi) in parseOpts(q.options)" :key="oi"
                     class="dq-option"
                     :class="{
                       'opt-correct': isCorrectOpt(q, oi),
                       'opt-wrong': isWrongStudentOpt(q, oi)
                     }">
                  <span class="opt-letter">{{ String.fromCharCode(65+oi) }}.</span>
                  <span class="opt-text">{{ opt }}</span>
                  <span v-if="isCorrectOpt(q, oi)" class="opt-badge correct">正确答案</span>
                  <span v-if="isWrongStudentOpt(q, oi)" class="opt-badge wrong">我的选择</span>
                  <span v-if="isCorrectAndChosen(q, oi)" class="opt-badge correct">✓ 我的选择</span>
                </div>
              </div>

              <!-- 答案对比 -->
              <div class="dq-ans-row">
                <div class="dq-ans student">
                  <span class="ans-lbl">我的答案：</span>
                  <span class="ans-val">{{ getStudentAns(q.id) || '（未作答）' }}</span>
                </div>
                <div v-if="!isSubjective(q)" class="dq-ans correct">
                  <span class="ans-lbl">正确答案：</span>
                  <span class="ans-val">{{ q.answer }}</span>
                </div>
              </div>

              <!-- 简答题参考答案 -->
              <div v-if="isSubjective(q)" class="dq-essay-ref">
                <div class="essay-ref-title">参考答案：</div>
                <div class="essay-ref-body">{{ q.answer }}</div>
              </div>

              <!-- 题目解析 -->
              <div v-if="q.analysis" class="dq-analysis">
                💡 解析：{{ q.analysis }}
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
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/http.js'
import router from '@/router/index.js'
import { Search, Refresh, Loading } from '@element-plus/icons-vue'

const loading = ref(true)
const records = ref([])
const keyword = ref('')
const statusFilter = ref('')

const typeTagMap = { '单选': '', '多选': 'success', '判断': 'warning', '简答': 'info' }

onMounted(() => {
  request.get('/submission/myRecords').then(res => {
    if (res) records.value = res.data || []
    loading.value = false
  })
})

const filteredRecords = computed(() => {
  return records.value.filter(r => {
    const matchKeyword = !keyword.value || r.examName?.includes(keyword.value)
    const matchStatus = !statusFilter.value || r.status === statusFilter.value
    return matchKeyword && matchStatus
  })
})

const summaryStats = computed(() => {
  const done = records.value.filter(r => r.status === '已提交')
  const scores = done.map(r => r.score).filter(s => s !== null)
  const avg = scores.length ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) : '-'
  const highest = scores.length ? Math.max(...scores) : '-'
  const passCount = done.filter(r => r.score >= 60).length
  return [
    { label: '参加考试', value: records.value.length, color: '#1976d2' },
    { label: '已完成', value: done.length, color: '#388e3c' },
    { label: '平均分', value: avg, color: '#f57c00' },
    { label: '最高分', value: highest, color: '#7b1fa2' },
    { label: '通过次数', value: passCount, color: '#0288d1' }
  ]
})

function getGrade(score) {
  if (score === null || score === undefined) return { cls: '', label: '-' }
  if (score >= 90) return { cls: 'excellent', label: '优秀' }
  if (score >= 75) return { cls: 'good', label: '良好' }
  if (score >= 60) return { cls: 'pass', label: '及格' }
  return { cls: 'fail', label: '不及格' }
}

function formatDate(dt) {
  if (!dt) return '-'
  return dt.replace('T', ' ').substring(0, 16)
}

function resetFilter() { keyword.value = ''; statusFilter.value = '' }
function goExams() { router.push('/student/examList') }
function continueExam(examId) { router.push('/student/takeExam/' + examId) }

// ========== 详情弹窗 ==========
const detailOpen = ref(false)
const detailRecord = ref(null)
const detailQuestions = ref([])
const detailAnswers = ref({})
const detailLoading = ref(false)

async function viewDetail(record) {
  detailRecord.value = record
  detailQuestions.value = []
  detailAnswers.value = {}
  detailOpen.value = true
  detailLoading.value = true
  try {
    if (record.answers) {
      try { detailAnswers.value = JSON.parse(record.answers) } catch {}
    }
    const res = await request.get('/question/byExam/' + record.examId)
    detailQuestions.value = res?.data || []
  } finally {
    detailLoading.value = false
  }
}

function getStudentAns(qid) {
  return detailAnswers.value[qid] || detailAnswers.value[String(qid)] || ''
}

function getResult(q) {
  if (isSubjective(q)) return 'essay'
  const student = getStudentAns(q.id)
  if (!student) return 'wrong'
  return answerMatches(q, student) ? 'correct' : 'wrong'
}

// 选项是否是正确答案
function isCorrectOpt(q, oi) {
  const letter = String.fromCharCode(65 + oi)
  return q.type === '多选'
    ? (q.answer || '').includes(letter)
    : q.answer === letter
}

// 选项是学生选了但选错的
function isWrongStudentOpt(q, oi) {
  const letter = String.fromCharCode(65 + oi)
  const student = getStudentAns(q.id)
  return student.includes(letter) && !isCorrectOpt(q, oi)
}

// 选项是正确答案且学生也选了
function isCorrectAndChosen(q, oi) {
  const letter = String.fromCharCode(65 + oi)
  const student = getStudentAns(q.id)
  return isCorrectOpt(q, oi) && student.includes(letter)
}

function parseOpts(optStr) {
  try { return JSON.parse(optStr) } catch { return [] }
}

const correctCount = computed(() =>
  detailQuestions.value.filter(q => !isSubjective(q) && getResult(q) === 'correct').length
)
const wrongCount = computed(() =>
  detailQuestions.value.filter(q => !isSubjective(q) && getResult(q) === 'wrong').length
)
</script>

<style scoped>
.my-records-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-header { margin-bottom: 4px; }

.page-title {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 6px;
}

.page-sub {
  font-size: 14px;
  color: #6b7280;
  margin: 0;
}

.stats-row {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.stat-card {
  flex: 1;
  min-width: 140px;
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06);
}

.stat-val {
  font-size: 32px;
  font-weight: 800;
  line-height: 1;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
  margin-top: 6px;
}

.filter-card { border-radius: 12px; }

.empty-wrap {
  background: #fff;
  border-radius: 12px;
  padding: 60px;
}

.record-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.record-card {
  border-radius: 14px;
  transition: all 0.25s;
}

.record-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 20px rgba(0,0,0,0.1) !important;
}

.record-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.record-date {
  font-size: 12px;
  color: #9ca3af;
}

.record-name {
  font-size: 15px;
  font-weight: 700;
  color: #1a1a2e;
  margin-bottom: 16px;
  line-height: 1.4;
}

.score-display {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.score-circle {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 3px solid;
}

.score-circle.excellent { border-color: #388e3c; background: #e8f5e9; }
.score-circle.good { border-color: #1976d2; background: #e3f2fd; }
.score-circle.pass { border-color: #f57c00; background: #fff3e0; }
.score-circle.fail { border-color: #d32f2f; background: #ffebee; }

.score-num { font-size: 22px; font-weight: 800; line-height: 1; }
.score-unit { font-size: 11px; color: #6b7280; }

.score-circle.excellent .score-num { color: #388e3c; }
.score-circle.good .score-num { color: #1976d2; }
.score-circle.pass .score-num { color: #f57c00; }
.score-circle.fail .score-num { color: #d32f2f; }

.grade-label {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 4px;
}

.grade-label.excellent { color: #388e3c; }
.grade-label.good { color: #1976d2; }
.grade-label.pass { color: #f57c00; }
.grade-label.fail { color: #d32f2f; }

.time-info { font-size: 12px; color: #9ca3af; }

.in-progress-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #f57c00;
  margin-bottom: 16px;
  padding: 10px 12px;
  background: #fff3e0;
  border-radius: 8px;
}

.record-footer { text-align: right; }

.record-card.clickable { cursor: pointer; }
.view-hint { font-size: 12px; color: #9ca3af; }
.record-card.clickable:hover .view-hint { color: #1976d2; }

/* ===== 详情弹窗 ===== */
.detail-overview {
  display: flex;
  gap: 0;
  background: linear-gradient(135deg, #1565c0, #1976d2);
  border-radius: 12px;
  padding: 20px;
  justify-content: space-around;
}

.overview-item {
  text-align: center;
  color: #fff;
}

.ov-val {
  font-size: 26px;
  font-weight: 800;
  color: #fff;
  line-height: 1;
}

.ov-val.excellent { color: #a5f3a5; }
.ov-val.good { color: #93c5fd; }
.ov-val.pass { color: #fcd34d; }
.ov-val.fail { color: #fca5a5; }

.ov-label { font-size: 12px; color: rgba(255,255,255,0.75); margin-top: 6px; }

/* 题目卡片 */
.dq-item {
  border: 1.5px solid #e5e7eb;
  border-radius: 10px;
  padding: 14px 16px;
  margin-bottom: 12px;
  transition: border-color 0.2s;
}

.dq-item.dq-correct { border-color: #bbf7d0; background: #f0fdf4; }
.dq-item.dq-wrong { border-color: #fecaca; background: #fff5f5; }
.dq-item.dq-essay { border-color: #bfdbfe; background: #eff6ff; }

.dq-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.dq-num {
  width: 24px; height: 24px;
  border-radius: 50%;
  background: #1976d2;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}

.dq-score-tag {
  font-size: 12px;
  color: #f57c00;
  font-weight: 600;
}

.dq-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a1a2e;
  line-height: 1.6;
  margin-bottom: 10px;
}

.dq-options { margin-bottom: 10px; }

.dq-option {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 13px;
  color: #4b5563;
  padding: 5px 10px;
  border-radius: 6px;
  margin-bottom: 4px;
  line-height: 1.5;
}

.dq-option.opt-correct {
  background: #dcfce7;
  color: #166534;
  font-weight: 500;
}

.dq-option.opt-wrong {
  background: #fee2e2;
  color: #991b1b;
}

.opt-letter { color: #1976d2; font-weight: 700; flex-shrink: 0; width: 20px; }
.opt-text { flex: 1; }

.opt-badge {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  flex-shrink: 0;
  margin-left: 4px;
}

.opt-badge.correct { background: #166534; color: #fff; }
.opt-badge.wrong { background: #991b1b; color: #fff; }

.dq-ans-row {
  display: flex;
  gap: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e5e7eb;
  margin-top: 8px;
}

.dq-ans {
  flex: 1;
  font-size: 13px;
  padding: 6px 10px;
  border-radius: 6px;
}

.dq-ans.student { background: #fffbeb; }
.dq-ans.correct { background: #f0fdf4; }

.ans-lbl { font-weight: 600; color: #374151; margin-right: 4px; }
.ans-val { font-family: monospace; font-weight: 700; font-size: 14px; }

.dq-ans.student .ans-val { color: #92400e; }
.dq-ans.correct .ans-val { color: #166534; }

.dq-essay-ref {
  margin-top: 10px;
  padding: 10px 12px;
  background: #f1f5f9;
  border-radius: 8px;
  border-left: 3px solid #94a3b8;
}

.essay-ref-title { font-size: 12px; color: #6b7280; font-weight: 600; margin-bottom: 4px; }
.essay-ref-body { font-size: 13px; color: #374151; line-height: 1.7; }

.dq-analysis {
  margin-top: 8px;
  font-size: 12px;
  color: #6b7280;
  padding: 6px 10px;
  background: #fafafa;
  border-radius: 6px;
  line-height: 1.6;
}
</style>
