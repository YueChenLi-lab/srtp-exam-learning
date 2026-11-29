<template>
  <div>
    <el-space direction="vertical" alignment="left" style="width: 100%">
      <el-card>
        <el-form ref="searchFormRef" :model="searchForm" inline>
          <el-form-item label="用户名" prop="username">
            <el-input v-model="searchForm.username" clearable placeholder="请输入用户名"></el-input>
          </el-form-item>
          <el-form-item label="班级" prop="className">
            <el-input v-model="searchForm.className" clearable placeholder="请输入班级"></el-input>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 130px">
              <el-option label="启用" value="启用" />
              <el-option label="禁用" value="禁用" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
          </el-form-item>
        </el-form>
        <el-space>
          <el-button type="primary" :icon="Plus" @click="add">新增</el-button>
          <el-button type="danger" :icon="Delete" @click="batchDelete(null)" :disabled="selectionRows.length <= 0">
            批量删除
          </el-button>
        </el-space>
      </el-card>

      <el-card>
        <el-table ref="tableRef" :data="listData" style="width: 100%" border
                  @selection-change="selectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column label="头像" width="80">
            <template #default="scope">
              <el-image style="width: 44px; height: 44px; border-radius: 6px" :src="scope.row.avatarUrl"
                        :preview-src-list="[scope.row.avatarUrl]" :preview-teleported="true" />
            </template>
          </el-table-column>
          <el-table-column prop="studentNo" label="学号" />
          <el-table-column prop="className" label="班级" />
          <el-table-column prop="tel" label="手机号" />
          <el-table-column prop="email" label="邮箱" width="160" />
          <el-table-column prop="status" label="状态" width="80">
            <template #default="scope">
              <el-tag :type="scope.row.status === '启用' ? 'success' : 'danger'" size="small">
                {{ scope.row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column fixed="right" label="高级操作" width="130">
            <template #default="scope">
              <div class="op-grid">
                <el-button type="success" :icon="RefreshLeft" @click="resetPassword(scope.row)">重置密码</el-button>
              </div>
            </template>
          </el-table-column>
          <el-table-column fixed="right" label="操作" width="190">
            <template #default="scope">
              <div class="op-grid">
                <el-button :icon="Edit" @click="edit(scope.row)">编辑</el-button>
                <el-button :icon="Delete" type="danger" @click="deleteOne(scope.row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 16px">
          <el-pagination @current-change="currentChange" @size-change="sizeChange"
                         :page-size="pageInfo.pageSize" :current-page="pageInfo.pageNum"
                         background layout="total, sizes, prev, pager, next"
                         :total="pageInfo.total" />
        </div>
      </el-card>
    </el-space>

    <el-dialog v-model="dialogOpen" v-if="dialogOpen" :title="formData.id ? '编辑学生' : '新增学生'" width="700px">
      <el-form ref="formRef" :model="formData" label-width="90px" inline>
        <el-form-item label="头像" prop="avatarUrl" style="width: 100%"
                      :rules="[{required:true,message:'请上传头像',trigger:['blur','change']}]">
          <MyUpLoad type="imageCard" :limit="1" :files="formData.avatarUrl"
                    @setFiles="formData.avatarUrl = $event" />
        </el-form-item>
        <el-form-item label="用户名" prop="username"
                      :rules="[{required:true,message:'不能为空',trigger:['blur','change']}]">
          <el-input v-model="formData.username" placeholder="用户名" :disabled="!!formData.id" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname"
                      :rules="[{required:true,message:'不能为空',trigger:['blur','change']}]">
          <el-input v-model="formData.nickname" placeholder="昵称" />
        </el-form-item>
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model="formData.studentNo" placeholder="学号" />
        </el-form-item>
        <el-form-item label="班级" prop="className">
          <el-input v-model="formData.className" placeholder="班级" />
        </el-form-item>
        <el-form-item label="手机号" prop="tel">
          <el-input v-model="formData.tel" placeholder="手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="formData.email" placeholder="邮箱" />
        </el-form-item>
        <el-form-item label="状态" prop="status"
                      :rules="[{required:true,message:'不能为空',trigger:['blur','change']}]">
          <el-radio-group v-model="formData.status">
            <el-radio label="启用" />
            <el-radio label="禁用" />
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :icon="Check" @click="submit">提交</el-button>
        <el-button :icon="Close" @click="dialogOpen = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import request from '@/utils/http.js'
import { Check, Close, Delete, Edit, Refresh, Plus, Search, RefreshLeft } from '@element-plus/icons-vue'
import { ref, toRaw } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import MyUpLoad from '@/components/MyUpload.vue'

const searchFormRef = ref()
const tableRef = ref()
const listData = ref([])
const pageInfo = ref({ pageNum: 1, pageSize: 10, total: 0 })
const searchForm = ref({})

getPageList()

function getPageList() {
  let data = Object.assign(toRaw(searchForm.value), toRaw(pageInfo.value))
  request.get('/student/page', { params: data }).then(res => {
    if (!res) return
    listData.value = res.data.list
    pageInfo.value.total = res.data.total
  })
}

function currentChange(e) { pageInfo.value.pageNum = e; getPageList() }
function sizeChange(e) { pageInfo.value.pageSize = e; getPageList() }
function search() { pageInfo.value.pageNum = 1; getPageList() }
function resetSearch() { searchFormRef.value.resetFields(); getPageList() }

const dialogOpen = ref(false)
const formData = ref({})
const formRef = ref()

function add() { dialogOpen.value = true; formData.value = { status: '启用' } }
function edit(row) { dialogOpen.value = true; formData.value = Object.assign({}, row) }

function submit() {
  formRef.value.validate((valid) => {
    if (!valid) { ElMessage({ message: '请填写必填项', type: 'warning' }); return }
    const api = formData.value.id
      ? request.put('/student/update', formData.value)
      : request.post('/student/add', formData.value)
    api.then(res => {
      if (!res) return
      dialogOpen.value = false
      ElMessage({ message: formData.value.id ? '更新成功' : '新增成功，默认密码：123456', type: 'success' })
      getPageList()
    })
  })
}

const selectionRows = ref([])
function selectionChange(rows) { selectionRows.value = rows }
function deleteOne(row) { batchDelete([row]) }

function batchDelete(rows) {
  if (!rows) rows = selectionRows.value
  let ids = rows.map(r => r.id)
  ElMessageBox.confirm(`确定删除ID为[${ids}]的学生吗?`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => {
    request.delete('/student/delBatch', { data: ids }).then(res => {
      if (!res) return
      ElMessage({ message: '删除成功', type: 'success' })
      getPageList()
    })
  }).catch(() => {
    tableRef.value.clearSelection()
  })
}

function resetPassword(row) {
  request.post('/common/resetPassword?type=STUDENT&id=' + row.id).then(res => {
    if (!res) return
    ElMessage({ message: '密码已重置为123456', type: 'success' })
  })
}
</script>

<style scoped>
.op-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
}
.op-grid :deep(.el-button) {
  width: 100%;
  box-sizing: border-box;
  margin: 0;
  justify-content: center;
}
</style>
