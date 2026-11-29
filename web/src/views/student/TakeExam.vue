<template>
  <div class="take-exam-page">
    <!-- 加载状态 -->
    <div v-if="loading" class="loading-wrap">
      <el-skeleton :rows="8" animated />
    </div>

    <!-- 已提交状态 -->
    <div v-else-if="submitted" class="result-wrap">
      <el-result
        :icon="finalScore >= exam.passScore ? 'success' : 'warning'"
        :title="finalScore >= exam.passScore ? '考试通过！恭喜你！' : '考试未通过，继续加油！'"
        :sub-title="`本次考试得分：${finalScore} / ${exam.totalScore} 分`"
      >
        <template #extra>
          <el-button type="primary" @click="goBack">返回考试列表</el-button>
          <el-button @click="goRecords">查看所有成绩</el-button>
        </template>
      </el-result>
    </div>

    <!-- 考试内容 -->
    <template v-else>
      <!-- 顶部信息栏 -->
      <el-card class="exam-header-card" shadow="never">
        <div class="exam-header">
          <div class="exam-info">
            <h2 class="exam-title">{{ exam.name }}</h2>
            <div class="exam-meta">
              <span>共 {{ questions.length }} 题</span>
              <span>·</span>
              <span>总分 {{ exam.totalScore }} 分</span>
              <span>·</span>
              <span>及格 {{ exam.passScore }} 分</span>
            </div>
          </div>
          <div class="timer-wrap" :class="{ urgent: timeLeft < 300 }">
            <el-icon><Timer /></el-icon>
            <span class="timer-text">{{ formatTime(timeLeft) }}</span>
          </div>
        </div>
        <!-- 答题进度 -->
        <div class="progress-wrap">
          <el-progress
            :percentage="questions.length > 0 ? Math.round(answeredCount / questions.length * 100) : 0"
            :color="progressColor"
            :stroke-width="8"
          />
          <span class="progress-text">已作答 {{ answeredCount }} / {{ questions.length }} 题</span>
        </div>
      </el-card>

      <!-- 题目区域 -->
      <div class="questions-area">
        <div class="questions-list">
          <!-- 空题目提示 -->
          <el-empty
            v-if="questions.length === 0"
            description="该考试暂未配置题目，请联系管理员"
            :image-size="120"
          />
          <el-card
            v-for="(q, idx) in questions"
            :key="q.id"
            :id="`q-${idx}`"
            class="question-card"
            shadow="hover"
          >
            <div class="q-header">
              <span class="q-number">第 {{ idx + 1 }} 题</span>
              <div style="display:flex;gap:6px;align-items:center">
                <el-tag size="small" :type="typeTagMap[q.type]">{{ q.type }}</el-tag>
                <el-tag size="small" :type="diffTagMap[q.difficulty]">{{ q.difficulty }}</el-tag>
                <span class="q-score">{{ q.score }}分</span>
              </div>
            </div>
            <div class="q-title">{{ q.title }}</div>
              <QuestionDiagram :text="q.imageText" />

            <!-- 单选题 -->
            <el-radio-group v-if="q.type === '单选'" v-model="answers[q.id]" class="options-group">
              <el-radio
                v-for="(opt, oi) in parseOptions(q.options)"
                :key="oi"
                :label="String.fromCharCode(65 + oi)"
              >
                <span class="opt-label">{{ String.fromCharCode(65 + oi) }}.</span>
                {{ opt }}
              </el-radio>
            </el-radio-group>

            <!-- 多选题 -->
            <el-checkbox-group v-else-if="q.type === '多选'" v-model="multiAnswers[q.id]" class="options-group">
              <el-checkbox
                v-for="(opt, oi) in parseOptions(q.options)"
                :key="oi"
                :label="String.fromCharCode(65 + oi)"
              >
                <span class="opt-label">{{ String.fromCharCode(65 + oi) }}.</span>
                {{ opt }}
              </el-checkbox>
            </el-checkbox-group>

            <!-- 判断题 -->
            <el-radio-group v-else-if="q.type === '判断'" v-model="answers[q.id]" class="options-group">
              <el-radio label="A">✅ 正确（A）</el-radio>
              <el-radio label="B">❌ 错误（B）</el-radio>
            </el-radio-group>

            <!-- 简答题 -->
            <el-input v-else-if="['填空', '图片'].includes(q.type)" v-model="answers[q.id]" maxlength="2000" placeholder="输入答案" />
            <div v-else-if="['简答', '主观', '解答'].includes(q.type)" class="essay-wrap">
              <el-input
                v-model="answers[q.id]"
                type="textarea"
                :rows="4"
                maxlength="2000"
                placeholder="请在此输入你的答案..."
                resize="none"
              />
            </div>

            <!-- AI解析按钮（在提交后才可见，或可选显示） -->
            <div v-if="q.answer" class="ai-hint-bar">
              <el-button
                size="small"
                :icon="MagicStick"
                type="info"
                plain
                :loading="aiAnalyzing[q.id]"
                @click="analyzeQuestion(q)"
              >AI解析此题</el-button>
              <div v-if="aiAnalysis[q.id]" class="ai-analysis-box">
                <div class="ai-analysis-title"><el-icon><MagicStick /></el-icon> AI解析</div>
                <div class="ai-analysis-text">{{ aiAnalysis[q.id].analysis }}</div>
                <div v-if="aiAnalysis[q.id].tips" class="ai-analysis-tips">
                  💡 {{ aiAnalysis[q.id].tips }}
                </div>
                <div v-if="aiAnalysis[q.id].keyPoints?.length" class="ai-key-points">
                  <el-tag v-for="kp in aiAnalysis[q.id].keyPoints" :key="kp" size="small" type="info" style="margin:2px">{{ kp }}</el-tag>
                </div>
              </div>
            </div>
          </el-card>
        </div>

        <!-- 右侧答题卡 -->
        <div class="answer-sheet">
          <el-card shadow="never" class="answer-sheet-card">
            <div class="sheet-title">答题卡</div>
            <div class="sheet-grid">
              <div
                v-for="(q, idx) in questions"
                :key="q.id"
                class="sheet-item"
                :class="{ answered: isAnswered(q) }"
                @click="scrollToQuestion(idx)"
              >
                {{ idx + 1 }}
              </div>
            </div>
            <div class="sheet-legend">
              <span class="legend-item">
                <span class="dot answered"></span> 已作答
              </span>
              <span class="legend-item">
                <span class="dot"></span> 未作答
              </span>
            </div>
            <el-button type="primary" style="width:100%;margin-top:16px" size="large" round
                       @click="confirmSubmit">
              提交考试
            </el-button>
            <div class="sheet-progress">
              已完成 {{ answeredCount }}/{{ questions.length }}
            </div>
          </el-card>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/http.js'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Timer, MagicStick } from '@element-plus/icons-vue'
import QuestionDiagram from '@/components/QuestionDiagram.vue'

const route = useRoute()
const router = useRouter()
const examId = parseInt(route.params.examId)

const loading = ref(true)
const submitted = ref(false)
const exam = ref({})
const questions = ref([])
const submission = ref(null)
const answers = ref({})
const multiAnswers = ref({})
const timeLeft = ref(0)
const finalScore = ref(0)
let timer = null

const typeTagMap = { '单选': '', '多选': 'success', '判断': 'warning', '简答': 'info' }
const diffTagMap = { '简单': 'success', '中等': 'warning', '困难': 'danger' }

onMounted(async () => {
  try {
    const [examRes, questionsRes, submissionRes] = await Promise.all([
      request.get('/exam/selectById/' + examId),
      request.get('/question/byExam/' + examId),
      request.get('/submission/check/' + examId)
    ])

    if (examRes) exam.value = examRes.data
    if (questionsRes) {
      questions.value = questionsRes.data || []
      questions.value.forEach(q => {
        if (q.type === '多选') multiAnswers.value[q.id] = []
        else answers.value[q.id] = ''
      })
    }

    if (submissionRes && submissionRes.data) {
      const sub = submissionRes.data
      if (sub.status === '已提交') {
        submitted.value = true
        finalScore.value = sub.score
        loading.value = false
        return
      }
      submission.value = sub
      if (sub.answers) {
        try {
          const saved = JSON.parse(sub.answers)
          Object.keys(saved).forEach(k => {
            const q = questions.value.find(q => q.id === parseInt(k))
            if (q && q.type === '多选') {
              multiAnswers.value[parseInt(k)] = saved[k].split('') 
            } else {
              answers.value[parseInt(k)] = saved[k]
            }
          })
        } catch {}
      }
    } else {
      const startRes = await request.post('/submission/start/' + examId)
      if (startRes) submission.value = startRes.data
    }

    timeLeft.value = (exam.value.duration || 120) * 60
    startTimer()
  } finally {
    loading.value = false
  }
})

onUnmounted(() => { if (timer) clearInterval(timer) })

function startTimer() {
  timer = setInterval(() => {
    timeLeft.value--
    if (timeLeft.value <= 0) {
      clearInterval(timer)
      ElMessage({ message: '考试时间到，自动提交', type: 'warning' })
      submitExam()
    }
  }, 1000)
}

function formatTime(secs) {
  const h = Math.floor(secs / 3600)
  const m = Math.floor((secs % 3600) / 60)
  const s = secs % 60
  if (h > 0) return `${h}:${String(m).padStart(2,'0')}:${String(s).padStart(2,'0')}`
  return `${String(m).padStart(2,'0')}:${String(s).padStart(2,'0')}`
}

function parseOptions(optStr) {
  try { return JSON.parse(optStr) } catch { return [] }
}

function isAnswered(q) {
  if (q.type === '多选') return multiAnswers.value[q.id]?.length > 0
  return !!(answers.value[q.id])
}

const answeredCount = computed(() => questions.value.filter(q => isAnswered(q)).length)

const progressColor = computed(() => {
  const total = questions.value.length
  if (!total) return '#1976d2'
  const pct = answeredCount.value / total
  if (pct >= 0.8) return '#388e3c'
  if (pct >= 0.5) return '#f57c00'
  return '#1976d2'
})

function scrollToQuestion(idx) {
  const el = document.getElementById('q-' + idx)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function buildAnswersJson() {
  const result = {}
  questions.value.forEach(q => {
    if (q.type === '多选') {
      result[q.id] = (multiAnswers.value[q.id] || []).join('')
    } else {
      result[q.id] = answers.value[q.id] || ''
    }
  })
  return JSON.stringify(result)
}

function confirmSubmit() {
  const unanswered = questions.value.length - answeredCount.value
  const msg = unanswered > 0
    ? `还有 ${unanswered} 道题未作答，确定要提交吗？`
    : '确定提交本次考试吗？'
  ElMessageBox.confirm(msg, '提交确认', {
    confirmButtonText: '确定提交',
    cancelButtonText: '继续作答',
    type: 'warning'
  }).then(() => submitExam()).catch(() => {})
}

let submitting = false
async function submitExam() {
  if (submitting || submitted.value || !submission.value) return
  submitting = true
  try {
    const response = await request.post('/submission/submit/' + submission.value.id, {answers: buildAnswersJson()})
    if (response?.code !== 200) return
    if (timer) clearInterval(timer)
    finalScore.value = response.data
    submitted.value = true
  } catch { /* Shared client shows API errors. */ } finally { submitting = false }
}

function goBack() { router.push('/student/examList') }
function goRecords() { router.push('/student/myRecords') }

// ============ AI 解析题目 ============
const aiAnalysis = ref({})
const aiAnalyzing = ref({})

async function analyzeQuestion(q) {
  if (aiAnalysis.value[q.id]) return // 已有解析不重复请求
  aiAnalyzing.value[q.id] = true
  try {
    const optText = q.options ? q.options : null
    const res = await request.post('/ai/analyzeQuestion', {
      question: q.title,
      options: optText,
      answer: q.answer
    })
    if (res && res.data) {
      aiAnalysis.value[q.id] = res.data
    }
  } catch (e) {
    ElMessage({ message: 'AI解析失败，请稍后重试', type: 'error' })
  } finally {
    aiAnalyzing.value[q.id] = false
  }
}
</script>

<style scoped>
.take-exam-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.loading-wrap, .result-wrap {
  background: #fff;
  border-radius: 16px;
  padding: 40px;
}

.exam-header-card {
  border-radius: 14px;
  border: none;
  background: linear-gradient(135deg, #1565c0, #1976d2);
}

.exam-header-card :deep(.el-card__body) {
  padding: 24px;
}

.exam-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.exam-title {
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 8px;
}

.exam-meta {
  display: flex;
  gap: 8px;
  color: rgba(255,255,255,0.8);
  font-size: 14px;
}

.timer-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(255,255,255,0.2);
  border-radius: 20px;
  padding: 8px 16px;
  color: #fff;
  font-size: 16px;
  backdrop-filter: blur(4px);
}

.timer-wrap.urgent {
  background: rgba(255, 76, 76, 0.3);
  animation: pulse 1s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

.timer-text { font-size: 22px; font-weight: 800; font-family: monospace; }

.progress-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
}

.progress-wrap :deep(.el-progress) { flex: 1; }

.progress-text {
  color: rgba(255,255,255,0.9);
  font-size: 13px;
  white-space: nowrap;
}

.questions-area {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}

.questions-list {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-card {
  border-radius: 14px;
  scroll-margin-top: 20px;
}

.q-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.q-number {
  font-size: 14px;
  font-weight: 700;
  color: #1976d2;
}

.q-score {
  font-size: 13px;
  color: #f57c00;
  font-weight: 600;
}

.q-title {
  font-size: 16px;
  color: #1a1a2e;
  line-height: 1.6;
  margin-bottom: 16px;
  font-weight: 500;
}

.options-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

/* 强制 el-radio / el-checkbox 撑满父容器 */
.options-group :deep(.el-radio),
.options-group :deep(.el-checkbox) {
  display: flex !important;
  align-items: center;
  width: 100% !important;
  margin-right: 0 !important;
  box-sizing: border-box;
  padding: 10px 14px;
  border: 1.5px solid #e5e7eb;
  border-radius: 8px;
  transition: all 0.2s;
  height: auto;
}

.options-group :deep(.el-radio:hover),
.options-group :deep(.el-checkbox:hover) {
  border-color: #1976d2;
  background: #f0f7ff;
}

.options-group :deep(.el-radio__label),
.options-group :deep(.el-checkbox__label) {
  white-space: normal;
  font-size: 14px;
  color: #374151;
  flex: 1;
  line-height: 1.5;
}

/* 兼容旧 class，保留 hover 等效果 */
.option-radio {
  width: 100%;
  box-sizing: border-box;
}

.opt-label {
  font-weight: 700;
  margin-right: 6px;
  color: #1976d2;
}

.essay-wrap { margin-top: 4px; }

.answer-sheet {
  width: 200px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
}

.answer-sheet-card {
  border-radius: 14px;
}

.sheet-title {
  font-weight: 700;
  font-size: 15px;
  color: #1a1a2e;
  margin-bottom: 14px;
}

.sheet-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 6px;
  margin-bottom: 12px;
}

.sheet-item {
  width: 30px;
  height: 30px;
  border-radius: 6px;
  border: 1.5px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
  color: #6b7280;
}

.sheet-item:hover { border-color: #1976d2; color: #1976d2; }

.sheet-item.answered {
  background: #1976d2;
  border-color: #1976d2;
  color: #fff;
}

.sheet-legend {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #6b7280;
}

.legend-item { display: flex; align-items: center; gap: 4px; }

.dot {
  width: 12px;
  height: 12px;
  border-radius: 3px;
  border: 1.5px solid #e5e7eb;
}

.dot.answered {
  background: #1976d2;
  border-color: #1976d2;
}

.sheet-progress {
  text-align: center;
  font-size: 13px;
  color: #6b7280;
  margin-top: 10px;
}

.ai-hint-bar {
  margin-top: 16px;
  border-top: 1px dashed #e5e7eb;
  padding-top: 12px;
}

.ai-analysis-box {
  margin-top: 12px;
  background: linear-gradient(135deg, #f0f7ff, #e8f4fd);
  border: 1px solid #bfdbfe;
  border-radius: 10px;
  padding: 14px 16px;
}

.ai-analysis-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
  color: #1565c0;
  font-size: 14px;
  margin-bottom: 8px;
}

.ai-analysis-text {
  font-size: 14px;
  color: #1a1a2e;
  line-height: 1.7;
  margin-bottom: 8px;
}

.ai-analysis-tips {
  font-size: 13px;
  color: #f57c00;
  background: #fff3e0;
  padding: 8px 10px;
  border-radius: 6px;
  margin-bottom: 8px;
}

.ai-key-points { margin-top: 6px; }
</style>
