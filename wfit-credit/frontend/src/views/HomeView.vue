<script setup lang="ts">
import { computed } from 'vue'
import { Card, Descriptions, DescriptionsItem, Empty, Tag } from 'ant-design-vue'

import { useAuthStore } from '@/stores/auth'
import { roleLabel } from '@/utils/role'

const auth = useAuthStore()

const profile = computed(() => auth.user?.profile)

const profileItems = computed(() => {
  const p = profile.value
  if (!p) {
    return []
  }
  if (p.studentNo) {
    return [
      { label: '学号', value: p.studentNo },
      { label: '专业', value: p.major ?? '—' },
      { label: '班级 ID', value: p.classId ?? '—' },
      { label: '学院 ID', value: p.collegeId ?? '—' },
    ]
  }
  return [
    { label: '工号', value: p.teacherNo ?? '—' },
    { label: '负责班级', value: p.classIds?.length ? p.classIds.join('、') : '—' },
  ]
})
</script>

<template>
  <div class="page-container">
    <Card>
      <template #title>
        <span>欢迎，{{ auth.displayName }}</span>
        <Tag color="blue" class="home__role">{{ roleLabel(auth.role) }}</Tag>
      </template>

      <Descriptions :column="{ xs: 1, sm: 2 }" bordered size="small">
        <DescriptionsItem label="账号">{{ auth.user?.account ?? '—' }}</DescriptionsItem>
        <DescriptionsItem v-for="item in profileItems" :key="item.label" :label="item.label">
          {{ item.value }}
        </DescriptionsItem>
      </Descriptions>
    </Card>

    <Card class="home__placeholder">
      <Empty description="功能模块开发中，将随后续任务逐步开放" />
    </Card>
  </div>
</template>

<style scoped>
.home__role {
  margin-left: 8px;
}

.home__placeholder {
  margin-top: 16px;
}
</style>
