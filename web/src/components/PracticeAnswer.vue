<template>
  <div class="answer">
    <QuestionDiagram :text="question.imageText" />
    <el-radio-group v-if="['单选', '判断'].includes(question.type)" v-model="value">
      <el-radio v-for="(item, i) in choices" :key="i" :value="letter(i)">{{ letter(i) }}. {{ item }}</el-radio>
    </el-radio-group>
    <el-checkbox-group v-else-if="question.type === '多选'" v-model="selected">
      <el-checkbox v-for="(item, i) in choices" :key="i" :value="letter(i)">{{ letter(i) }}. {{ item }}</el-checkbox>
    </el-checkbox-group>
    <el-input v-else v-model="value" :type="subjective ? 'textarea' : 'text'" :rows="3"
      maxlength="2000" aria-label="你的答案" placeholder="输入答案" />
    <el-button class="action" type="primary" :disabled="!answer.trim()" :loading="loading" @click="check()">
      {{ subjective ? '对照参考答案' : '检查答案' }}
    </el-button>
    <div v-if="feedback" class="feedback">
      <el-tag :type="feedback.outcome === 'correct' ? 'success' : feedback.outcome === 'incorrect' ? 'danger' : 'info'">
        {{ {correct: '已答对', incorrect: '已记入错题本', review: '等待自评'}[feedback.outcome] }}
      </el-tag>
      <p>参考答案：{{ feedback.reference }}</p>
      <p v-if="feedback.analysis">{{ feedback.analysis }}</p>
      <div v-if="feedback.outcome === 'review'">
        <el-button size="small" :loading="loading" @click="check(true)">自评正确</el-button>
        <el-button size="small" :loading="loading" @click="check(false)">加入错题本</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import QuestionDiagram from './QuestionDiagram.vue'
const props = defineProps({ question: {type: Object, required: true}, submit: {type: Function, required: true} })
const emit = defineEmits(['checked'])
const value = ref('')
const selected = ref([])
const loading = ref(false)
const feedback = ref(null)
const subjective = computed(() => ['主观', '解答', '简答'].includes(props.question.type))
const choices = computed(() => props.question.type === '判断' ? ['正确', '错误'] : props.question.options || [])
const answer = computed(() => props.question.type === '多选' ? selected.value.join('') : value.value)
const letter = i => String.fromCharCode(65 + i)
watch(answer, () => { feedback.value = null })
async function check(selfCorrect) {
  loading.value = true
  const original = answer.value
  try {
    const result = await props.submit({answer: original, selfCorrect})
    if (original === answer.value && result?.code === 200) {
      feedback.value = result.data
      if (result.data.outcome !== 'review') emit('checked', result.data)
    }
  } catch {
    // The shared request handler displays API errors.
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.answer :deep(.el-radio-group), .answer :deep(.el-checkbox-group) { display: grid; gap: 4px; }
.answer :deep(.el-radio__label), .answer :deep(.el-checkbox__label) { white-space: normal; }
.answer :deep(.el-radio), .answer :deep(.el-checkbox) { height: auto; margin: 4px 0; }
.action { margin: 12px 0; }
.feedback { background: #f3f7fb; padding: 12px; border-radius: 8px; line-height: 1.6; }
.feedback p { margin-top: 5px; white-space: pre-wrap; overflow-wrap: anywhere; }
</style>
