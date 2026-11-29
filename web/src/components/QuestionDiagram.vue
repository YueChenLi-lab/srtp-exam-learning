<template>
  <svg v-if="text" class="diagram" role="img" :aria-label="text" :viewBox="'0 0 600 ' + height">
    <rect x="1" y="1" width="598" :height="height - 2" rx="18" fill="#f0f7ff" stroke="#b6cde7" />
    <circle cx="34" cy="33" r="9" fill="#1b639f" />
    <path d="M34 45V56H51" fill="none" stroke="#1b639f" stroke-width="3" />
    <text v-for="(line, i) in lines" :key="i" x="63" :y="43 + i * 27" font-size="20" fill="#173248">{{ line }}</text>
  </svg>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ text: String })
const lines = computed(() => (props.text || '').split(/\r?\n/).flatMap(line => {
  const wrapped = []
  let current = '', width = 0
  for (const character of line) {
    const step = /^[\x00-\x7F]$/.test(character) ? 1 : 2
    if (width + step > 48) {
      wrapped.push(current)
      current = ''
      width = 0
    }
    current += character
    width += step
  }
  wrapped.push(current)
  return wrapped
}))
const height = computed(() => Math.max(76, lines.value.length * 27 + 36))
</script>

<style scoped>
.diagram { display: block; width: min(100%, 600px); margin: 12px 0; }
</style>
