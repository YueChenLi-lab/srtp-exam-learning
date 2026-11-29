export const isSubjective = question => ['简答', '主观', '解答'].includes(question.type)

export function answerMatches(question, submitted) {
  const normalize = value => (value || '').normalize('NFKC').trim().replace(/\s+/g, ' ').toLowerCase()
  const letters = value => [...new Set((value || '').trim().toUpperCase().replace(/[\s,，、]/g, ''))].sort().join('')
  if (!normalize(submitted) || !normalize(question.answer) || isSubjective(question)) return false
  if (question.type === '多选') return letters(submitted) === letters(question.answer)
  if (['填空', '图片'].includes(question.type)) {
    return question.answer.split('||').some(value => normalize(value) === normalize(submitted))
  }
  return normalize(submitted) === normalize(question.answer)
}
