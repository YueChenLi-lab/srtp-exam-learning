<template>
  <div class="student-home">
    <!-- 欢迎横幅 -->
    <el-card class="hero-card" shadow="never">
      <div class="hero-content">
        <div class="hero-text">
          <h2 class="hero-title">你好，{{ currentUser.nickname || currentUser.username }} 👋</h2>
          <p class="hero-sub">加油学习，知识改变命运！今日目标：完成至少一场考试</p>
          <div style="display:flex;gap:12px;margin-top:20px">
            <el-button type="primary" size="large" round @click="goExamList">
              <el-icon><Document /></el-icon> 去参加考试
            </el-button>
            <el-button size="large" round @click="goRecords">
              <el-icon><DataAnalysis /></el-icon> 查看成绩
            </el-button>
          </div>
        </div>
        <div class="hero-stats">
          <div class="mini-stat" v-for="s in miniStats" :key="s.label">
            <div class="mini-val" :style="{color: s.color}">{{ s.value }}</div>
            <div class="mini-label">{{ s.label }}</div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 进行中的考试 -->
    <div class="section">
      <div class="section-header">
        <span class="section-title">进行中的考试</span>
        <el-button text type="primary" @click="goExamList">查看全部</el-button>
      </div>
      <div v-if="activeExams.length === 0" class="empty-area">
        <el-empty description="暂无进行中的考试" :image-size="80" />
      </div>
      <div class="exam-cards" v-else>
        <el-card
          v-for="exam in activeExams.slice(0, 3)"
          :key="exam.id"
          class="exam-card"
          shadow="hover"
          @click="startExam(exam)"
        >
          <div class="exam-card-header">
            <el-tag type="success" size="small">进行中</el-tag>
            <span class="exam-score">{{ exam.totalScore }}分</span>
          </div>
          <h3 class="exam-name">{{ exam.name }}</h3>
          <p class="exam-desc">{{ exam.description || '暂无描述' }}</p>
          <div class="exam-meta">
            <span><el-icon><Timer /></el-icon> {{ exam.duration }}分钟</span>
            <span><el-icon><Trophy /></el-icon> 及格 {{ exam.passScore }}分</span>
          </div>
          <el-button type="primary" style="width:100%;margin-top:14px" round>
            立即参加
          </el-button>
        </el-card>
      </div>
    </div>

    <!-- 最近成绩 -->
    <div class="section">
      <div class="section-header">
        <span class="section-title">最近考试成绩</span>
        <el-button text type="primary" @click="goRecords">查看全部</el-button>
      </div>
      <div v-if="recentRecords.length === 0" class="empty-area">
        <el-empty description="暂无考试记录" :image-size="80" />
      </div>
      <div class="record-cards" v-else>
        <el-card
          v-for="record in recentRecords.slice(0, 4)"
          :key="record.id"
          class="record-card"
          shadow="hover"
        >
          <div class="record-header">
            <el-tag :type="record.status === '已提交' ? 'success' : 'warning'" size="small">{{ record.status }}</el-tag>
            <span v-if="record.score !== null" class="record-score" :class="record.score >= 60 ? 'pass' : 'fail'">
              {{ record.score }}分
            </span>
          </div>
          <div class="record-name">{{ record.examName }}</div>
          <div class="record-time">{{ record.submitTime || record.startTime }}</div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/http.js'
import router from '@/router/index.js'
import tools from '@/utils/tools.js'
import { Document, DataAnalysis, Timer, Trophy } from '@element-plus/icons-vue'

const currentUser = ref(tools.getCurrentUser() || {})
const activeExams = ref([])
const recentRecords = ref([])

onMounted(() => {
  request.get('/exam/active').then(res => {
    if (res) activeExams.value = res.data || []
  })
  request.get('/submission/myRecords').then(res => {
    if (res) recentRecords.value = res.data || []
  })
})

const miniStats = computed(() => [
  { label: '参加考试', value: recentRecords.value.length, color: '#1976d2' },
  { label: '已完成', value: recentRecords.value.filter(r => r.status === '已提交').length, color: '#388e3c' },
  { label: '平均分', value: avgScore.value, color: '#f57c00' }
])

const avgScore = computed(() => {
  const done = recentRecords.value.filter(r => r.score !== null)
  if (done.length === 0) return '-'
  return Math.round(done.reduce((sum, r) => sum + r.score, 0) / done.length)
})

function goExamList() { router.push('/student/examList') }
function goRecords() { router.push('/student/myRecords') }
function startExam(exam) { router.push('/student/takeExam/' + exam.id) }
</script>

<style scoped>
.student-home {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.hero-card {
  background: linear-gradient(135deg, #1565c0 0%, #1976d2 60%, #42a5f5 100%);
  border: none;
  border-radius: 16px;
  overflow: hidden;
}

.hero-card :deep(.el-card__body) {
  padding: 32px;
}

.hero-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.hero-text { flex: 1; }

.hero-title {
  color: #fff;
  font-size: 26px;
  font-weight: 700;
  margin: 0 0 8px;
}

.hero-sub {
  color: rgba(255,255,255,0.85);
  font-size: 15px;
  margin: 0;
}

.hero-stats {
  display: flex;
  gap: 24px;
  flex-shrink: 0;
}

.mini-stat {
  text-align: center;
  background: rgba(255,255,255,0.15);
  border-radius: 12px;
  padding: 16px 20px;
  backdrop-filter: blur(6px);
}

.mini-val {
  font-size: 28px;
  font-weight: 800;
  color: #fff;
}

.mini-label {
  font-size: 12px;
  color: rgba(255,255,255,0.8);
  margin-top: 4px;
}

.section { }

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title {
  font-size: 18px;
  font-weight: 700;
  color: #1a1a2e;
}

.empty-area {
  background: #fff;
  border-radius: 12px;
  padding: 40px;
}

.exam-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.exam-card {
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s;
}

.exam-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(25, 118, 210, 0.15) !important;
}

.exam-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.exam-score {
  font-weight: 700;
  color: #f57c00;
  font-size: 15px;
}

.exam-name {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 8px;
  line-height: 1.4;
}

.exam-desc {
  font-size: 13px;
  color: #6b7280;
  margin: 0 0 12px;
  line-height: 1.5;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.exam-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #6b7280;
}

.exam-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.record-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.record-card {
  border-radius: 12px;
  cursor: default;
}

.record-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.record-score {
  font-size: 20px;
  font-weight: 800;
}

.record-score.pass { color: #388e3c; }
.record-score.fail { color: #d32f2f; }

.record-name {
  font-size: 14px;
  font-weight: 600;
  color: #1a1a2e;
  margin-bottom: 6px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.record-time {
  font-size: 12px;
  color: #9ca3af;
}
</style>
