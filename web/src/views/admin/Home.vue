<template>
  <div class="dashboard">
    <!-- 欢迎横幅 -->
    <el-card class="welcome-card" shadow="never">
      <div class="welcome-content">
        <div>
          <h2 class="welcome-title">欢迎回来，{{ currentUser.nickname || currentUser.username }} 👋</h2>
          <p class="welcome-sub">今天是 {{ todayStr }}，系统运行一切正常</p>
        </div>
        <img src="@/assets/logo.png" class="welcome-logo" />
      </div>
    </el-card>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :xs="24" :sm="12" :lg="6" v-for="item in statCards" :key="item.label">
        <el-card class="stat-card" shadow="hover" :style="{ borderTop: `4px solid ${item.color}` }">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ item.value }}</div>
              <div class="stat-label">{{ item.label }}</div>
            </div>
            <div class="stat-icon-wrap" :style="{ background: item.bg }">
              <el-icon :style="{ color: item.color, fontSize: '28px' }">
                <component :is="item.icon" />
              </el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快捷功能 -->
    <el-card class="quick-card" shadow="never">
      <template #header>
        <span class="section-title">快捷功能</span>
      </template>
      <div class="quick-grid">
        <div class="quick-item" v-for="item in quickActions" :key="item.label" @click="goTo(item.path)">
          <div class="quick-icon" :style="{ background: item.bg }">
            <el-icon :style="{ color: item.color, fontSize: '24px' }">
              <component :is="item.icon" />
            </el-icon>
          </div>
          <span class="quick-label">{{ item.label }}</span>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import request from '@/utils/http.js'
import router from '@/router/index.js'
import tools from '@/utils/tools.js'
import {
  UserFilled, Avatar, EditPen, Tickets, DataAnalysis, Plus
} from '@element-plus/icons-vue'

const currentUser = ref(tools.getCurrentUser() || {})

const stats = ref({ studentCount: 0, questionCount: 0, examCount: 0, submissionCount: 0, avgScore: 0 })

onMounted(() => {
  request.get('/stats/overview').then(res => {
    if (res && res.data) stats.value = res.data
  })
})

const statCards = computed(() => [
  { label: '学生总数', value: stats.value.studentCount, icon: UserFilled, color: '#1976d2', bg: '#e3f2fd' },
  { label: '题库题目', value: stats.value.questionCount, icon: EditPen, color: '#388e3c', bg: '#e8f5e9' },
  { label: '考试总数', value: stats.value.examCount, icon: Tickets, color: '#f57c00', bg: '#fff3e0' },
  { label: '提交记录', value: stats.value.submissionCount, icon: DataAnalysis, color: '#7b1fa2', bg: '#f3e5f5' }
])

const quickActions = [
  { label: '添加学生', path: '/admin/student', icon: UserFilled, color: '#1976d2', bg: '#e3f2fd' },
  { label: '添加题目', path: '/admin/question', icon: EditPen, color: '#388e3c', bg: '#e8f5e9' },
  { label: '创建考试', path: '/admin/exam', icon: Tickets, color: '#f57c00', bg: '#fff3e0' },
  { label: '查看记录', path: '/admin/submission', icon: DataAnalysis, color: '#7b1fa2', bg: '#f3e5f5' },
  { label: '管理员管理', path: '/admin/admin', icon: Avatar, color: '#0288d1', bg: '#e1f5fe' }
]

const todayStr = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${['星期日','星期一','星期二','星期三','星期四','星期五','星期六'][d.getDay()]}`
})

function goTo(path) {
  router.push(path)
}
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-card {
  background: linear-gradient(135deg, #1565c0 0%, #1976d2 100%);
  border: none;
}

.welcome-card :deep(.el-card__body) {
  padding: 24px 28px;
}

.welcome-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.welcome-title {
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 8px;
}

.welcome-sub {
  color: rgba(255,255,255,0.8);
  margin: 0;
  font-size: 14px;
}

.welcome-logo {
  width: 64px;
  height: 64px;
  border-radius: 16px;
  opacity: 0.9;
}

.stats-row {
  margin-top: 4px;
}

.stat-card {
  cursor: default;
}

.stat-card :deep(.el-card__body) {
  padding: 20px;
}

.stat-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: #1a1a2e;
  line-height: 1;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
  margin-top: 6px;
}

.stat-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a2e;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 20px 16px;
  border-radius: 12px;
  transition: all 0.2s;
  background: #f9fafb;
}

.quick-item:hover {
  background: #f0f4f8;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}

.quick-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.quick-label {
  font-size: 13px;
  color: #374151;
  font-weight: 500;
  white-space: nowrap;
}
</style>
