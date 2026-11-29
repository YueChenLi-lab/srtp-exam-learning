<template>
  <div class="analysis-page">
    <!-- 班级统计 -->
    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#1976d2"><DataAnalysis /></el-icon>
              班级平均分统计
            </div>
          </template>
          <div ref="classChartRef" class="chart-area"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#388e3c"><TrendCharts /></el-icon>
              各考试通过率
            </div>
          </template>
          <div ref="passRateChartRef" class="chart-area"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#f57c00"><PieChart /></el-icon>
              全平台分数段分布
            </div>
          </template>
          <div ref="scoreDistChartRef" class="chart-area"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#7b1fa2"><Menu /></el-icon>
              题库知识点分布
            </div>
          </template>
          <div ref="categoryChartRef" class="chart-area"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-title">
              <el-icon style="color:#0288d1"><List /></el-icon>
              班级成绩详情
            </div>
          </template>
          <el-table :data="classStats" border size="small" style="width:100%">
            <el-table-column prop="className" label="班级" />
            <el-table-column prop="examCount" label="答题次数" width="90" />
            <el-table-column prop="avgScore" label="平均分" width="80">
              <template #default="scope">
                <span :style="{color: scope.row.avgScore >= 60 ? '#388e3c' : '#d32f2f', fontWeight:700}">
                  {{ scope.row.avgScore }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="maxScore" label="最高分" width="80" />
            <el-table-column prop="minScore" label="最低分" width="80" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/http.js'
import { DataAnalysis, TrendCharts, PieChart, Menu, List } from '@element-plus/icons-vue'

const classChartRef = ref()
const passRateChartRef = ref()
const scoreDistChartRef = ref()
const categoryChartRef = ref()
const classStats = ref([])

onMounted(async () => {
  const [classRes, passRateRes, scoreDistRes, categoryRes] = await Promise.all([
    request.get('/analysis/classStats'),
    request.get('/analysis/examPassRate'),
    request.get('/analysis/scoreDistribution'),
    request.get('/analysis/categoryStats')
  ])

  await nextTick()

  if (classRes && classRes.data) {
    classStats.value = classRes.data
    renderClassChart(classRes.data)
  }
  if (passRateRes && passRateRes.data) renderPassRateChart(passRateRes.data)
  if (scoreDistRes && scoreDistRes.data) renderScoreDistChart(scoreDistRes.data)
  if (categoryRes && categoryRes.data) renderCategoryChart(categoryRes.data)
})

function renderClassChart(data) {
  if (!data.length) return
  const chart = echarts.init(classChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.className || '未分班') },
    yAxis: { type: 'value', name: '平均分', max: 100 },
    series: [{
      name: '平均分',
      type: 'bar',
      data: data.map(d => ({ value: d.avgScore, itemStyle: { color: d.avgScore >= 60 ? '#1976d2' : '#ef5350', borderRadius: [4, 4, 0, 0] } })),
      label: { show: true, position: 'top', formatter: '{c}分' }
    }]
  })
}

function renderPassRateChart(data) {
  if (!data.length) return
  const chart = echarts.init(passRateChartRef.value)
  const passRate = data.map(d => d.total > 0 ? Math.round(d.passCount * 100 / d.total) : 0)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['参加人数', '通过率(%)'] },
    grid: { left: '3%', right: '4%', bottom: '8%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.examName), axisLabel: { rotate: 15, overflow: 'truncate', width: 80 } },
    yAxis: [
      { type: 'value', name: '人数' },
      { type: 'value', name: '通过率(%)', max: 100 }
    ],
    series: [
      { name: '参加人数', type: 'bar', data: data.map(d => d.total), itemStyle: { color: '#42a5f5', borderRadius: [4, 4, 0, 0] } },
      { name: '通过率(%)', type: 'line', yAxisIndex: 1, data: passRate, itemStyle: { color: '#66bb6a' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 8 }
    ]
  })
}

function renderScoreDistChart(data) {
  if (!data.length) {
    const chart = echarts.init(scoreDistChartRef.value)
    chart.setOption({ title: { text: '暂无数据', left: 'center', top: 'center', textStyle: { color: '#9ca3af' } } })
    return
  }
  const chart = echarts.init(scoreDistChartRef.value)
  const colors = ['#4caf50', '#8bc34a', '#ffc107', '#ff9800', '#f44336']
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
    legend: { bottom: 10, left: 'center', itemGap: 8 },
    series: [{
      name: '分数分布',
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '45%'],
      data: data.map((d, i) => ({ name: d.scoreRange, value: d.count, itemStyle: { color: colors[i] } })),
      label: { formatter: '{b}\n{c}人' },
      emphasis: { itemStyle: { shadowBlur: 10 } }
    }]
  })
}

function renderCategoryChart(data) {
  if (!data.length) return
  const chart = echarts.init(categoryChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '8%', containLabel: true },
    xAxis: { type: 'value', name: '题目数' },
    yAxis: { type: 'category', data: data.map(d => d.category).reverse(), axisLabel: { overflow: 'truncate', width: 80 } },
    series: [{
      name: '题目数',
      type: 'bar',
      data: data.map(d => d.total).reverse(),
      itemStyle: { color: '#ab47bc', borderRadius: [0, 4, 4, 0] },
      label: { show: true, position: 'right' }
    }]
  })
}
</script>

<style scoped>
.analysis-page { display: flex; flex-direction: column; }

.chart-card { border-radius: 12px; }

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #1a1a2e;
}

.chart-area { height: 280px; width: 100%; }
</style>
