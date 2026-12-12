<script setup lang="ts">
import { useRouter } from 'vue-router'
import { Button, Result } from 'ant-design-vue'

const router = useRouter()
</script>

<template>
  <div class="page-container">
    <Result status="403" title="403" sub-title="抱歉，您无权访问该页面。">
      <template #extra>
        <Button type="primary" @click="router.replace('/')">返回首页</Button>
      </template>
    </Result>
  </div>
</template>
