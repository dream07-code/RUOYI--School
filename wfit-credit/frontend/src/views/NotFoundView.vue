<script setup lang="ts">
import { useRouter } from 'vue-router'
import { Button, Result } from 'ant-design-vue'

const router = useRouter()
</script>

<template>
  <div class="page-container">
    <Result status="404" title="404" sub-title="抱歉，页面不存在。">
      <template #extra>
        <Button type="primary" @click="router.replace('/')">返回首页</Button>
      </template>
    </Result>
  </div>
</template>
