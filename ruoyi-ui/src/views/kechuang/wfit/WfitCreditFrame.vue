<template>
  <div class="wfit-credit-frame" v-loading="loading" element-loading-text="正在加载学分申报系统…">
    <iframe
      class="wfit-credit-frame__inner"
      :src="src"
      frameborder="no"
      allow="clipboard-read; clipboard-write"
      @load="loading = false"
    />
  </div>
</template>

<script setup>
/**
 * 学分申报（WFIT-credit）嵌入容器。
 *
 * <p>为什么不直接用若依自带的 InnerLink：那个组件把 `src` 写死成 prop（默认 "/"），
 * 路由的 path 不会传进 iframe，结果一定白屏。这里在自己的模块里写一个容器，
 * 目标地址由本文件控制，既不动若依核心，也不需要改菜单表以外的配置。
 *
 * <p>菜单配置：sys_menu.path = '/wfit-credit'，component = 'kechuang/wfit/WfitCreditFrame'，
 * is_frame = 0（内嵌，不开新窗口）。
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'

// 子项目地址：开发期 5174，部署时改成同域路径或网关地址即可
const TARGET = import.meta.env.VITE_WFIT_URL || 'http://127.0.0.1:5174'
const src = TARGET
const loading = ref(true)
const height = ref('calc(100vh - 84px)')

function syncHeight() {
  // 若依外壳：顶栏 50 + 标签栏 34 左右，留一点余量给滚动条
  height.value = Math.max(320, window.innerHeight - 94) + 'px'
}

onMounted(() => {
  syncHeight()
  window.addEventListener('resize', syncHeight)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncHeight)
})
</script>

<style scoped>
.wfit-credit-frame {
  width: 100%;
  overflow: hidden;
}

.wfit-credit-frame__inner {
  width: 100%;
  height: v-bind(height);
  border: 0;
  display: block;
  background: #fff;
}
</style>
