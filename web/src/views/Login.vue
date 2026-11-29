<template>
  <div class="login-page">
    <div class="login-bg"></div>
    <div class="login-container">
      <div class="login-left">
        <div class="left-content">
          <img src="../assets/logo.png" class="big-logo" alt="logo" />
          <h1 class="system-name">浦东电力公司培训系统</h1>
          <p class="system-desc">在线培训与考试一体化平台</p>
          <div class="features">
            <div class="feature-item">
              <el-icon class="feature-icon"><Document /></el-icon>
              <span>丰富题库，智能出题</span>
            </div>
            <div class="feature-item">
              <el-icon class="feature-icon"><Timer /></el-icon>
              <span>在线考试，实时计时</span>
            </div>
            <div class="feature-item">
              <el-icon class="feature-icon"><DataAnalysis /></el-icon>
              <span>自动评分，成绩分析</span>
            </div>
          </div>
        </div>
      </div>
      <div class="login-right">
        <el-card class="login-card" shadow="always">
          <div class="card-header">
            <h2 class="card-title">欢迎登录</h2>
            <p class="card-subtitle">请选择您的角色并登录</p>
          </div>

          <!-- 角色切换 -->
          <div class="role-tabs">
            <div
              class="role-tab"
              :class="{ active: formData.type === 'STUDENT' }"
              @click="formData.type = 'STUDENT'"
            >
              <el-icon><UserFilled /></el-icon>
              学生登录
            </div>
            <div
              class="role-tab"
              :class="{ active: formData.type === 'ADMIN' }"
              @click="formData.type = 'ADMIN'"
            >
              <el-icon><Setting /></el-icon>
              管理员登录
            </div>
          </div>

          <el-form :model="formData" label-width="0px" ref="formRef" class="login-form">
            <el-form-item prop="username" :rules="[{required:true,message:'请输入账号',trigger:['blur','change']}]">
              <el-input
                :prefix-icon="User"
                placeholder="请输入账号"
                v-model.trim="formData.username"
                clearable
                size="large"
              />
            </el-form-item>
            <el-form-item prop="password" :rules="[{required:true,message:'请输入密码',trigger:['blur','change']}]">
              <el-input
                :prefix-icon="Lock"
                placeholder="请输入密码"
                show-password
                v-model.trim="formData.password"
                clearable
                size="large"
                @keyup.enter="submitForm"
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                style="width: 100%"
                size="large"
                :loading="loading"
                @click="submitForm"
              >
                登 录
              </el-button>
            </el-form-item>
            <div class="form-links">
              <router-link to="/register">没有账号？去注册</router-link>
              <span>忘记密码请联系管理员</span>
            </div>
          </el-form>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/utils/http.js'
import { User, Lock, UserFilled, Setting, Document, Timer, DataAnalysis } from '@element-plus/icons-vue'
import router from '@/router/index.js'

const formData = ref({
  username: '',
  password: '',
  type: 'STUDENT'
})

const formRef = ref(null)
const loading = ref(false)

const submitForm = () => {
  formRef.value.validate((valid) => {
    if (!valid) return
    loading.value = true
    http.post('/common/login', formData.value).then(res => {
      if (!res) return
      ElMessage({ message: '登录成功，正在跳转', type: 'success' })
      localStorage.setItem('token', res.data)
      http.get('/common/currentUser').then(res1 => {
        let currentUser = res1.data
        localStorage.setItem('currentUser', JSON.stringify(currentUser))
        if (currentUser.type === 'STUDENT') {
          router.push({ path: '/student' })
        } else {
          router.push({ path: '/admin' })
        }
      })
    }).finally(() => {
      loading.value = false
    })
  })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  position: relative;
  overflow: hidden;
}

.login-bg {
  position: fixed;
  inset: 0;
  background: url('../assets/login.png') no-repeat center center;
  background-size: cover;
  filter: brightness(0.6);
  z-index: 0;
}

.login-container {
  position: relative;
  z-index: 1;
  display: flex;
  width: 100%;
  min-height: 100vh;
}

.login-left {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.left-content {
  text-align: center;
  color: #fff;
}

.big-logo {
  width: 90px;
  height: 90px;
  border-radius: 20px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.3);
  margin-bottom: 20px;
}

.system-name {
  font-size: 36px;
  font-weight: 800;
  margin: 0 0 12px;
  text-shadow: 0 2px 8px rgba(0,0,0,0.3);
  letter-spacing: 2px;
}

.system-desc {
  font-size: 16px;
  color: rgba(255,255,255,0.85);
  margin-bottom: 40px;
}

.features {
  display: flex;
  flex-direction: column;
  gap: 16px;
  text-align: left;
  max-width: 280px;
  margin: 0 auto;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 15px;
  color: rgba(255,255,255,0.9);
  background: rgba(255,255,255,0.12);
  padding: 12px 16px;
  border-radius: 10px;
  backdrop-filter: blur(6px);
}

.feature-icon {
  font-size: 20px;
  color: #ffd700;
}

.login-right {
  width: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.login-card {
  width: 100%;
  border-radius: 16px;
  overflow: hidden;
}

.card-header {
  text-align: center;
  margin-bottom: 24px;
}

.card-title {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 6px;
}

.card-subtitle {
  font-size: 14px;
  color: #6b7280;
  margin: 0;
}

.role-tabs {
  display: flex;
  background: #f3f4f6;
  border-radius: 10px;
  padding: 4px;
  margin-bottom: 24px;
  gap: 4px;
}

.role-tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.25s;
}

.role-tab.active {
  background: #fff;
  color: #1976d2;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.login-form {
  margin-top: 4px;
}

.form-links {
  display: flex;
  justify-content: space-between;
  margin-top: -8px;
}

.form-links a {
  font-size: 13px;
  color: #1976d2;
  text-decoration: none;
}

.form-links a:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .login-left { display: none; }
  .login-right { width: 100%; padding: 20px; }
}
</style>
