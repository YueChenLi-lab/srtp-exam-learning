<template>
  <div class="main-context">
    <el-card class="box-card">
      <el-space direction="vertical" style="width: 100%" size="large">
        <el-space>
          <img src="../assets/logo.png" width="100%" style="width: 48px; border-radius: 8px;">
          <el-space direction="vertical" style="width: 100%" size="small">
            <h2 style="margin:0">注册账号</h2>
            <span style="font-size: 13px; color: #9ca3af">浦东电力公司培训系统</span>
          </el-space>
        </el-space>
        <el-form :model="formData" label-width="80px" :rules="rules" ref="formRef" style="width: 100%">
          <el-form-item label="用户类型" prop="type"
                        :rules="[{required:true,message:'请选择类型',trigger:['blur','change']}]">
            <el-select v-model="formData.type" placeholder="请选择用户类型" style="width: 200px">
              <el-option label="学生" value="STUDENT"></el-option>
              <el-option label="管理员" value="ADMIN"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="头像" prop="avatarUrl" style="width: 100%"
                        :rules="[{required:true,message:'请选择头像',trigger:['blur','change']}]">
            <MyUpLoad type="imageCard" :limit="1" :files="formData.avatarUrl"
                      @setFiles="formData.avatarUrl = $event"></MyUpLoad>
          </el-form-item>
          <el-form-item label="用户名" prop="username"
                        :rules="[{required:true,message:'请输入用户名',trigger:['blur','change']}]">
            <el-input style="width: 200px" placeholder="请输入用户名" v-model.trim="formData.username" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password"
                        :rules="[{required:true,message:'请输入密码',trigger:['blur','change']}]">
            <el-input style="width: 200px" placeholder="请输入密码" show-password v-model.trim="formData.password" clearable />
          </el-form-item>
          <el-form-item label="昵称" prop="nickname"
                        :rules="[{required:true,message:'请输入昵称',trigger:['blur','change']}]">
            <el-input style="width: 200px" placeholder="请输入昵称" v-model.trim="formData.nickname" clearable />
          </el-form-item>
          <template v-if="formData.type === 'STUDENT'">
            <el-form-item label="学号" prop="studentNo">
              <el-input style="width: 200px" placeholder="请输入学号（选填）" v-model.trim="formData.studentNo" clearable />
            </el-form-item>
            <el-form-item label="班级" prop="className">
              <el-input style="width: 200px" placeholder="请输入班级（选填）" v-model.trim="formData.className" clearable />
            </el-form-item>
          </template>
          <el-form-item label="">
            <el-space direction="vertical" alignment="left" style="width: 100%">
              <el-button @click="submitForm()" type="primary" style="width: 100%">注 册</el-button>
              <router-link to="/login">
                <span style="float: right; font-size: 13px; color: #1976d2">已有账号？去登录</span>
              </router-link>
            </el-space>
          </el-form-item>
        </el-form>
      </el-space>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/utils/http.js'
import MyUpLoad from '@/components/MyUpload.vue'
import router from '@/router/index.js'

const formRef = ref(null)
const formData = ref({
  type: 'STUDENT',
  username: '',
  nickname: '',
  avatarUrl: '',
  password: '',
  studentNo: '',
  className: ''
})

const rules = ref({
  username: [{ required: true, message: '请输入用户名称', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
})

const submitForm = () => {
  formRef.value.validate((valid) => {
    if (!valid) return
    http.put('/common/register', formData.value).then(res => {
      if (!res) return
      ElMessage({ message: '注册成功，正在跳转', type: 'success' })
      router.push({ path: '/login' })
    })
  })
}
</script>

<style scoped>
.main-context {
  height: 100vh;
  background: url('../assets/login.png') no-repeat center center fixed;
  background-size: cover;
  display: flex;
  justify-content: center;
  align-items: center;
}

.box-card {
  width: 380px;
  margin: 0 auto;
}
</style>
