<template>
  <div class="student-wrapper">
    <!-- 顶部导航栏 -->
    <header class="student-header">
      <div class="header-inner">
        <div class="header-logo">
          <img src="@/assets/logo.png" class="logo-img" alt="logo" />
          <span class="logo-title">浦东电力公司培训系统</span>
        </div>
        <el-menu
          mode="horizontal"
          :default-active="useRoute().path"
          class="student-nav-menu"
          :ellipsis="false"
          router
          background-color="transparent"
          text-color="#fff"
          active-text-color="#ffd700"
        >
          <el-menu-item index="/student">
            <el-icon><HomeFilled /></el-icon>
            首页
          </el-menu-item>
          <el-menu-item index="/student/examList">
            <el-icon><Document /></el-icon>
            考试列表
          </el-menu-item>
          <el-menu-item index="/student/myRecords">
            <el-icon><DataAnalysis /></el-icon>
            我的成绩
          </el-menu-item>
          <el-menu-item index="/student/analysis">
            <el-icon><TrendCharts /></el-icon>
            学习分析
          </el-menu-item>
          <el-menu-item index="/student/practice">资料练习</el-menu-item>
          <el-menu-item index="/student/wrongBook">错题本</el-menu-item>
        </el-menu>
        <div class="header-user">
          <el-dropdown v-if="isUserLogin">
            <div class="user-info">
              <el-avatar :size="34" :src="currentUser.avatarUrl" class="user-avatar">
                <el-icon><UserFilled /></el-icon>
              </el-avatar>
              <span class="user-name">{{ currentUser.nickname || currentUser.username }}</span>
              <el-icon class="arrow-icon"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="editCurrentUser">
                  <el-icon><User /></el-icon> 个人信息
                </el-dropdown-item>
                <el-dropdown-item @click="editPassword">
                  <el-icon><Lock /></el-icon> 修改密码
                </el-dropdown-item>
                <el-dropdown-item divided @click="logout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主体内容 -->
    <main class="student-main">
      <router-view />
    </main>

    <!-- 底部 -->
    <footer class="student-footer">
      <span>© 2026 浦东电力公司培训系统</span>
    </footer>
  </div>
</template>

<script setup>
import tools from '@/utils/tools.js'
import { ref } from 'vue'
import router from '@/router/index.js'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import {
  HomeFilled, Document, DataAnalysis, UserFilled,
  ArrowDown, User, Lock, SwitchButton, TrendCharts
} from '@element-plus/icons-vue'

const isUserLogin = ref(tools.isLogin())
const currentUser = ref(tools.getCurrentUser())

function logout() {
  ElMessage({ message: '退出登录成功', type: 'success' })
  localStorage.clear()
  router.push({ path: '/login' })
}

function editCurrentUser() {
  router.push({ path: '/student/editCurrentUser' })
}

function editPassword() {
  router.push({ path: '/student/editPassword' })
}
</script>

<style scoped>
.student-wrapper {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f0f4f8;
}

.student-header {
  background: linear-gradient(135deg, #1565c0 0%, #1976d2 60%, #2196f3 100%);
  box-shadow: 0 2px 12px rgba(21, 101, 192, 0.3);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-inner {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 20px;
}

.header-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.logo-img {
  width: 36px;
  height: 36px;
  border-radius: 8px;
}

.logo-title {
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  white-space: nowrap;
  letter-spacing: 1px;
}

.student-nav-menu {
  flex: 1;
  border-bottom: none !important;
  background: transparent !important;
}

.student-nav-menu :deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.85) !important;
  font-size: 15px;
  border-bottom: none !important;
  transition: all 0.2s;
}

.student-nav-menu :deep(.el-menu-item:hover),
.student-nav-menu :deep(.el-menu-item.is-active) {
  background-color: rgba(255, 255, 255, 0.15) !important;
  color: #ffd700 !important;
  border-radius: 6px;
  border-bottom: none !important;
}

.header-user {
  flex-shrink: 0;
  margin-left: auto;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 10px;
  border-radius: 20px;
  transition: background 0.2s;
}

.user-info:hover {
  background: rgba(255, 255, 255, 0.15);
}

.user-avatar {
  background-color: rgba(255, 255, 255, 0.2);
}

.user-name {
  color: #fff;
  font-size: 14px;
  font-weight: 500;
}

.arrow-icon {
  color: rgba(255, 255, 255, 0.7);
  font-size: 12px;
}

.student-main {
  flex: 1;
  max-width: 1280px;
  width: 100%;
  margin: 24px auto;
  padding: 0 24px;
  box-sizing: border-box;
}

.student-footer {
  text-align: center;
  padding: 16px;
  color: #9ca3af;
  font-size: 13px;
  background: #fff;
  border-top: 1px solid #e5e7eb;
}
</style>
