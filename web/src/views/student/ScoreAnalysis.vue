<template>
  <div class="analysis-page">
    <div class="page-header">
      <h2 class="page-title">学习分析</h2>
      <p class="page-sub">了解你的学习情况，发现弱项，持续进步</p>
    </div>

    <!-- 个人统计数据 -->
    <div class="stats-row">
      <div class="stat-card" v-for="s in personalStats" :key="s.label" :style="{borderTop:`4px solid ${s.color}`}">
        <div class="stat-val" :style="{color: s.color}">{{ s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
      </div>
    </div>

    <el-row :gutter="16" style="margin-top:16px">
      <!-- 分数趋势 -->
      <el-col :span="16">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#1976d2"><TrendCharts /></el-icon>
              我的分数趋势
            </div>
          </template>
          <div v-if="!scoreTrend.length" class="empty-chart">
            <el-empty description="暂无成绩数据" :image-size="70" />
          </div>
          <div v-else ref="trendChartRef" class="chart-area"></div>
        </el-card>
      </el-col>

      <!-- 各考试得分 -->
      <el-col :span="8">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#f57c00"><PieChart /></el-icon>
              通过 / 未通过
            </div>
          </template>
          <div v-if="!examScores.length" class="empty-chart">
            <el-empty description="暂无数据" :image-size="70" />
          </div>
          <div v-else ref="pieChartRef" class="chart-area"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- AI 弱项分析 -->
    <el-card shadow="hover" style="margin-top:16px;border-radius:12px">
      <template #header>
        <div style="display:flex;align-items:center;justify-content:space-between">
          <div class="card-title">
            <el-icon style="color:#388e3c"><MagicStick /></el-icon>
            AI智能弱项分析
          </div>
          <el-button type="primary" size="small" :icon="MagicStick" :loading="aiLoading" @click="loadAiAnalysis">
            {{ aiResult ? '重新分析' : '开始AI分析' }}
          </el-button>
        </div>
      </template>
      <div v-if="aiLoading" style="text-align:center;padding:30px">
        <el-icon class="is-loading" style="font-size:36px;color:#1976d2"><Loading /></el-icon>
        <p style="color:#6b7280;margin-top:12px">AI正在分析你的学习情况...</p>
      </div>
      <div v-else-if="aiResult" class="ai-result">
        <div class="ai-summary">{{ aiResult.summary }}</div>
        <el-row :gutter="16" style="margin-top:16px">
          <el-col :span="12">
            <div class="ai-section-title">⚠️ 薄弱环节</div>
            <div v-if="!aiResult.weakPoints?.length" style="color:#9ca3af;font-size:13px">暂无明显薄弱点</div>
            <el-tag v-for="(w, i) in (aiResult.weakPoints || [])" :key="i" type="danger"
                    style="margin:4px;font-size:13px">{{ w }}</el-tag>
          </el-col>
          <el-col :span="12">
            <div class="ai-section-title">📚 学习建议</div>
            <div v-for="(s, i) in (aiResult.suggestions || [])" :key="i" class="ai-suggestion-item">
              {{ i + 1 }}. {{ s }}
            </div>
          </el-col>
        </el-row>
        <div class="ai-encouragement">💪 {{ aiResult.encouragement }}</div>
      </div>
      <div v-else class="ai-placeholder">
        <el-empty description="点击「开始AI分析」，获取个性化学习建议" :image-size="80" />
      </div>
    </el-card>

    <!-- 历次考试详情表 -->
    <el-card shadow="hover" style="margin-top:16px;border-radius:12px">
      <template #header>
        <div class="card-title">
          <el-icon style="color:#7b1fa2"><List /></el-icon>
          历次考试详情
        </div>
      </template>
      <el-empty v-if="!examScores.length" description="暂无考试记录" :image-size="80">
        <el-button type="primary" @click="$router.push('/student/examList')">去参加考试</el-button>
      </el-empty>
      <el-table v-else :data="examScores" border style="width:100%">
        <el-table-column prop="examName" label="考试名称" show-overflow-tooltip />
        <el-table-column prop="score" label="得分" width="90">
          <template #default="scope">
            <span :style="{fontWeight:700, color: scope.row.score >= scope.row.passScore ? '#388e3c' : '#d32f2f'}">
              {{ scope.row.score }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column prop="passScore" label="及格分" width="80" />
        <el-table-column label="得分率" width="120">
          <template #default="scope">
            <el-progress
              :percentage="Math.round(scope.row.score / scope.row.totalScore * 100)"
              :color="scope.row.score >= scope.row.passScore ? '#388e3c' : '#d32f2f'"
              :stroke-width="8"
            />
          </template>
        </el-table-column>
        <el-table-column label="结果" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.score >= scope.row.passScore ? 'success' : 'danger'" size="small">
              {{ scope.row.score >= scope.row.passScore ? '通过' : '未通过' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/http.js'
import { TrendCharts, PieChart, List, MagicStick, Loading } from '@element-plus/icons-vue'

const scoreTrend = ref([])
const examScores = ref([])
const trendChartRef = ref()
const pieChartRef = ref()

onMounted(async () => {
  const [trendRes, scoresRes] = await Promise.all([
    request.get('/analysis/myScoreTrend'),
    request.get('/analysis/myExamScores')
  ])
  if (trendRes && trendRes.data) scoreTrend.value = trendRes.data
  if (scoresRes && scoresRes.data) examScores.value = scoresRes.data

  await nextTick()
  if (scoreTrend.value.length) renderTrendChart()
  if (examScores.value.length) renderPieChart()
})

const personalStats = computed(() => {
  const scores = examScores.value.map(e => e.score)
  const avg = scores.length ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) : '-'
  const best = scores.length ? Math.max(...scores) : '-'
  const passCount = examScores.value.filter(e => e.score >= e.passScore).length
  const passRate = examScores.value.length ? Math.round(passCount / examScores.value.length * 100) : '-'
  return [
    { label: '参加考试', value: examScores.value.length, color: '#1976d2' },
    { label: '通过次数', value: passCount, color: '#388e3c' },
    { label: '平均分', value: avg, color: '#f57c00' },
    { label: '最高分', value: best, color: '#7b1fa2' },
    { label: '通过率', value: passRate !== '-' ? passRate + '%' : '-', color: '#0288d1' }
  ]
})

function renderTrendChart() {
  const chart = echarts.init(trendChartRef.value)
  const dates = scoreTrend.value.map(d => {
    const dt = d.submitTime || ''
    return dt.substring(0, 10)
  })
  const scores = scoreTrend.value.map(d => d.score)
  chart.setOption({
    tooltip: { trigger: 'axis', formatter: params => `${params[0].name}<br/>得分: <b>${params[0].value}</b>分` },
    grid: { left: '3%', right: '4%', bottom: '5%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: dates, axisLabel: { rotate: 30 } },
    yAxis: { type: 'value', name: '分数', min: 0, max: 100 },
    series: [{
      name: '得分',
      type: 'line',
      data: scores,
      smooth: true,
      symbol: 'circle',
      symbolSize: 10,
      lineStyle: { color: '#1976d2', width: 3 },
      itemStyle: { color: '#1976d2' },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(25,118,210,0.3)' }, { offset: 1, color: 'rgba(25,118,210,0.02)' }] } },
      markLine: { data: [{ type: 'average', name: '平均分', lineStyle: { color: '#f57c00', type: 'dashed' } }] }
    }]
  })
}

// ============ AI 弱项分析 ============
const aiResult = ref(null)
const aiLoading = ref(false)

async function loadAiAnalysis() {
  aiLoading.value = true
  try {
    const res = await request.get('/ai/analyzeMyWeakPoints')
    if (res && res.data) aiResult.value = res.data
  } finally {
    aiLoading.value = false
  }
}

function renderPieChart() {
  const passCount = examScores.value.filter(e => e.score >= e.passScore).length
  const failCount = examScores.value.length - passCount
  const chart = echarts.init(pieChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}次 ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['40%', '62%'],
      center: ['50%', '48%'],
      data: [
        { name: '通过', value: passCount, itemStyle: { color: '#4caf50' } },
        { name: '未通过', value: failCount, itemStyle: { color: '#ef5350' } }
      ],
      label: { formatter: '{b}\n{c}次', lineHeight: 18 },
      labelLine: { length: 12, length2: 8 },
      emphasis: { itemStyle: { shadowBlur: 10 } }
    }]
  })
}
</script>

<style scoped>
.analysis-page { display: flex; flex-direction: column; gap: 0; }

.page-header { margin-bottom: 16px; }

.page-title { font-size: 24px; font-weight: 700; color: #1a1a2e; margin: 0 0 6px; }

.page-sub { font-size: 14px; color: #6b7280; margin: 0; }

.stats-row { display: flex; gap: 16px; flex-wrap: wrap; margin-bottom: 0; }

.stat-card {
  flex: 1;
  min-width: 130px;
  background: #fff;
  border-radius: 12px;
  padding: 18px;
  text-align: center;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06);
}

.stat-val { font-size: 28px; font-weight: 800; line-height: 1; }
.stat-label { font-size: 13px; color: #6b7280; margin-top: 6px; }

.chart-card { border-radius: 12px; }

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #1a1a2e;
}

.chart-area { height: 320px; width: 100%; }

.empty-chart { height: 320px; display: flex; align-items: center; justify-content: center; }

.ai-result { padding: 4px 0; }

.ai-summary {
  font-size: 15px;
  color: #1a1a2e;
  line-height: 1.7;
  padding: 14px 16px;
  background: linear-gradient(135deg, #f0f7ff, #e8f4fd);
  border-left: 4px solid #1976d2;
  border-radius: 6px;
}

.ai-section-title {
  font-size: 14px;
  font-weight: 700;
  color: #374151;
  margin-bottom: 10px;
}

.ai-suggestion-item {
  font-size: 13px;
  color: #374151;
  padding: 6px 0;
  border-bottom: 1px solid #f3f4f6;
  line-height: 1.6;
}

.ai-encouragement {
  margin-top: 16px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #f0fdf4, #dcfce7);
  border-left: 4px solid #4caf50;
  border-radius: 6px;
  font-size: 14px;
  color: #1a5c2e;
  font-weight: 500;
}

.ai-placeholder { padding: 20px 0; }
</style>
