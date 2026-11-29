<template>
  <el-card>
    <template #header><h2>从文本出题</h2></template>
    <el-form label-position="top">
      <el-form-item label="参考资料">
        <el-input v-model="form.text" type="textarea" :rows="7" maxlength="20000" show-word-limit
          placeholder="例如：欧姆定律：在温度不变时，电流等于电压除以电阻。可逐行填写术语和说明。" />
      </el-form-item>
      <el-form-item label="题型">
        <el-checkbox-group v-model="form.types">
          <el-checkbox v-for="type in types" :key="type" :value="type">{{ type }}题</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <div class="settings">
        <el-form-item label="每种题型数量"><el-input-number v-model="form.perType" :min="1" :max="5" /></el-form-item>
        <el-form-item label="难度">
          <el-select v-model="form.difficulty" style="width:110px">
            <el-option v-for="name in ['简单', '中等', '困难']" :key="name" :label="name" :value="name" />
          </el-select>
        </el-form-item>
        <el-form-item label="出题方式">
          <el-select v-model="form.engine" style="width:145px">
            <el-option value="local" label="本地出题" /><el-option value="ai" label="DeepSeek AI" />
          </el-select>
        </el-form-item>
      </div>
      <el-alert v-if="form.engine === 'ai'" type="info" :closable="false" title="AI 出题会把参考资料发送给已配置的 AI 服务。" />
      <el-button type="primary" :loading="busy" :disabled="!form.types.length || form.text.trim().length < 12"
        @click="generate">生成题目</el-button>
    </el-form>
  </el-card>
  <el-card v-if="drafts.length" class="preview">
    <template #header><h2>预览并保存（{{ drafts.length }} 题）</h2></template>
    <el-alert v-if="shortfall" type="info" :closable="false" title="当前材料的独立知识点较少，因此本次返回的题目少于请求数量。" />
    <article v-for="(question, index) in drafts" :key="question.key" class="draft">
      <el-checkbox v-model="question.selected">{{ index + 1 }}. {{ question.type }}题 · {{ question.category }}</el-checkbox>
      <el-input v-model="question.title" aria-label="题干" />
      <el-input v-if="question.type === '图片'" v-model="question.imageText" type="textarea" maxlength="500" aria-label="图卡线索" />
      <QuestionDiagram :text="question.imageText" />
      <p v-for="(option, i) in options(question)" :key="i">{{ String.fromCharCode(65 + i) }}. {{ option }}</p>
      <el-input v-model="question.answer" aria-label="参考答案">
        <template #prepend>参考答案</template>
      </el-input>
    </article>
    <el-button type="success" :loading="saving" :disabled="!drafts.some(x => x.selected)" @click="save">保存所选到题库</el-button>
  </el-card>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/http'
import QuestionDiagram from '@/components/QuestionDiagram.vue'

const types = ['单选', '多选', '填空', '图片', '主观', '解答']
const form = reactive({text: '', types: [...types], difficulty: '中等', perType: 1, engine: 'local'})
const drafts = ref([])
const shortfall = ref(false)
const busy = ref(false)
const saving = ref(false)
const options = q => q.options ? JSON.parse(q.options) : []

async function generate() {
  if (form.perType * form.types.length > 20) return ElMessage.warning('单次最多生成 20 道题')
  busy.value = true
  try {
    const result = await request.post('/learning/questions/generate', form, {timeout: 120000})
    if (result?.code === 200) {
      drafts.value = result.data.map((q, key) => ({...q, key, selected: true}))
      shortfall.value = drafts.value.length < form.perType * form.types.length
    }
  } catch { /* API errors are handled by the shared client. */ } finally { busy.value = false }
}

async function save() {
  saving.value = true
  const selected = drafts.value.filter(q => q.selected)
  try {
    const result = await request.post('/learning/questions/save', selected.map(({selected, key, ...q}) => q))
    if (result?.code === 200) {
      drafts.value = drafts.value.filter(q => !selected.includes(q))
      ElMessage.success('已保存 ' + result.data.length + ' 道题')
    }
  } catch { /* API errors are handled by the shared client. */ } finally { saving.value = false }
}
</script>

<style scoped>
.settings { display: flex; gap: 18px; flex-wrap: wrap; }
.preview { margin-top: 18px; }
.draft { display: grid; gap: 8px; margin: 16px 0; border-bottom: 1px solid #e1e8ef; padding-bottom: 16px; }
.el-alert { margin-bottom: 12px; }
</style>
