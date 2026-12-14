<script setup>
import { computed } from 'vue'

const props = defineProps({
  reasons: {
    type: String,
    default: '',
  },
})

const items = computed(() => {
  const reasons = [
    ...new Set(
      (props.reasons ?? '')
        .split(/[；;\r\n]+/)
        .map((reason) => reason.trim().replace(/[。]+$/, ''))
        .filter(Boolean),
    ),
  ]
  const applicantMismatch = reasons.find((reason) => /^申报人「[^」]+」不在材料的获奖名单中/.test(reason))
  if (!applicantMismatch) return reasons

  return reasons.filter((reason) => {
    if (reason === applicantMismatch) return true
    const aboutApplicant = /申报人|本人|获奖人姓名/.test(reason)
    const aboutRecipients = /获奖名单|获奖人|获奖者/.test(reason)
    const missingFromList = /不一致|不匹配|不在|未见|未列|未出现|名单中无|缺少申报人/.test(reason)
    return !(aboutApplicant && aboutRecipients && missingFromList)
  })
})
</script>

<template>
  <ol v-if="items.length" class="ai-reasons">
    <li v-for="item in items" :key="item" class="ai-reasons__item">{{ item }}</li>
  </ol>
  <span v-else>未给出具体说明</span>
</template>

<style scoped>
.ai-reasons {
  margin: 0;
  padding-inline-start: 1.4em;
}
</style>
