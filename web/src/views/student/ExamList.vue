<template>
  <div class="exam-list-page">
    <div class="page-header">
      <h2 class="page-title">考试列表</h2>
      <p class="page-sub">参加在线考试，检验你的学习成果</p>
    </div>

    <!-- 筛选 -->
    <el-card class="filter-card" shadow="never">
      <el-row :gutter="12" align="middle">
        <el-col :span="8">
          <el-input v-model="keyword" placeholder="搜索考试名称..." clearable :prefix-icon="Search"
                    @input="filterExams" />
        </el-col>
        <el-col :span="4">
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width:100%" @change="filterExams">
            <el-option label="全部" value="" />
            <el-option label="进行中" value="进行中" />
            <el-option label="未发布" value="未发布" />
            <el-option label="已结束" value="已结束" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-button :icon="Refresh" @click="resetFilter">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <!-- 考试卡片网格 -->
    <div v-loading="loading">
      <div v-if="filteredExams.length === 0" class="empty-wrap">
        <el-empty description="暂无考试" :image-size="100" />
      </div>
      <div class="exam-grid" v-else>
        <el-card
          v-for="exam in filteredExams"
          :key="exam.id"
          class="exam-card"
          shadow="hover"
        >
          <div class="card-top">
            <el-tag
              :type="statusTypeMap[exam.status]"
              size="small"
              class="status-tag"
            >{{ exam.status }}</el-tag>
            <el-tag type="warning" size="small" v-if="recordMap[exam.id]">
              {{ recordMap[exam.id].status === '已提交' ? '已完成' : '进行中' }}
            </el-tag>
          </div>
          <h3 class="card-title">{{ exam.name }}</h3>
          <p class="card-desc">{{ exam.description || '暂无考试描述' }}</p>
          <div class="card-info">
            <div class="info-item">
              <el-icon class="info-icon"><Timer /></el-icon>
              <span>{{ exam.duration }} 分钟</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon" style="color:#f57c00"><Trophy /></el-icon>
              <span>总分 {{ exam.totalScore }} 分</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon" style="color:#388e3c"><CircleCheck /></el-icon>
              <span>及格 {{ exam.passScore }} 分</span>
            </div>
          </div>
          <div class="card-footer">
            <!-- 已提交 -->
            <template v-if="recordMap[exam.id] && recordMap[exam.id].status === '已提交'">
              <div class="score-result" :class="recordMap[exam.id].score >= exam.passScore ? 'pass' : 'fail'">
                得分: {{ recordMap[exam.id].score }} 分
              </div>
              <el-button type="info" plain disabled round style="width:100%">已完成</el-button>
            </template>
            <!-- 进行中的提交 -->
            <template v-else-if="recordMap[exam.id] && recordMap[exam.id].status === '进行中'">
              <el-button type="warning" round style="width:100%" @click="continueExam(exam)">
                <el-icon><VideoPlay /></el-icon> 继续作答
              </el-button>
            </template>
            <!-- 可参加 -->
            <template v-else>
              <el-button
                :type="exam.status === '进行中' ? 'primary' : 'info'"
                :disabled="exam.status !== '进行中'"
                round
                style="width:100%"
                @click="startExam(exam)"
              >
                <el-icon><VideoPlay /></el-icon>
                {{ exam.status === '进行中' ? '立即参加' : (exam.status === '已结束' ? '已结束' : '未开放') }}
              </el-button>
            </template>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/http.js'
import router from '@/router/index.js'
import { Search, Refresh, Timer, Trophy, CircleCheck, VideoPlay } from '@element-plus/icons-vue'

const loading = ref(true)
const allExams = ref([])
const myRecords = ref([])
const keyword = ref('')
const statusFilter = ref('')

const statusTypeMap = { '进行中': 'success', '未发布': 'info', '已结束': 'danger' }

onMounted(async () => {
  await Promise.all([loadExams(), loadMyRecords()])
  loading.value = false
})

async function loadExams() {
  const res = await request.get('/exam/list')
  if (res) allExams.value = res.data || []
}

async function loadMyRecords() {
  const res = await request.get('/submission/myRecords')
  if (res) myRecords.value = res.data || []
}

const recordMap = computed(() => {
  const map = {}
  myRecords.value.forEach(r => { map[r.examId] = r })
  return map
})

const filteredExams = computed(() => {
  return allExams.value.filter(exam => {
    const matchKeyword = !keyword.value || exam.name.includes(keyword.value)
    const matchStatus = !statusFilter.value || exam.status === statusFilter.value
    return matchKeyword && matchStatus
  })
})

function filterExams() {}
function resetFilter() { keyword.value = ''; statusFilter.value = '' }

function startExam(exam) {
  router.push('/student/takeExam/' + exam.id)
}

function continueExam(exam) {
  router.push('/student/takeExam/' + exam.id)
}
</script>

<style scoped>
.exam-list-page {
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

.filter-card { border-radius: 12px; }

.empty-wrap {
  background: #fff;
  border-radius: 12px;
  padding: 60px;
}

.exam-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.exam-card {
  border-radius: 14px;
  transition: all 0.25s;
  display: flex;
  flex-direction: column;
}

.exam-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 28px rgba(25, 118, 210, 0.12) !important;
}

.exam-card :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px;
}

.card-top {
  display: flex;
  gap: 6px;
  margin-bottom: 12px;
}

.card-title {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 8px;
  line-height: 1.4;
}

.card-desc {
  font-size: 13px;
  color: #6b7280;
  margin: 0 0 16px;
  line-height: 1.6;
  flex: 1;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;
  padding: 12px;
  background: #f9fafb;
  border-radius: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #374151;
}

.info-icon { color: #1976d2; }

.card-footer { margin-top: auto; }

.score-result {
  text-align: center;
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 8px;
}

.score-result.pass { color: #388e3c; }
.score-result.fail { color: #d32f2f; }
</style>
