<script setup>
import { computed } from "vue";
import { RefreshRight, WarningFilled } from "@element-plus/icons-vue";
const props = defineProps({
  message: { default: "\u6570\u636E\u6682\u65F6\u65E0\u6CD5\u52A0\u8F7D\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5\u3002" },
  showBack: { default: false }
});
const emit = defineEmits(["retry", "back"]);
const safeMessage = computed(() => props.message || "\u6570\u636E\u6682\u65F6\u65E0\u6CD5\u52A0\u8F7D\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5\u3002");
</script>

<template>
  <section class="dashboard-error" role="alert">
    <el-icon><WarningFilled /></el-icon>
    <div>
      <strong>看板加载失败</strong>
      <p>{{ safeMessage }}</p>
    </div>
    <div class="dashboard-error__actions">
      <el-button :icon="RefreshRight" type="primary" @click="emit('retry')">重新加载</el-button>
      <el-button v-if="showBack" @click="emit('back')">返回首页</el-button>
    </div>
  </section>
</template>

<style scoped>
.dashboard-error {
  display: grid;
  min-height: 220px;
  place-items: center;
  padding: 28px;
  text-align: center;
  border: 1px solid var(--el-color-danger-light-5);
  border-radius: 8px;
  background: var(--el-color-danger-light-9);
}

.dashboard-error > .el-icon {
  color: var(--el-color-danger);
  font-size: 30px;
}

.dashboard-error strong {
  color: var(--app-ink);
}

.dashboard-error p {
  margin: 8px 0 0;
  color: var(--app-muted);
}

.dashboard-error__actions {
  display: flex;
  gap: 10px;
}
</style>
