<script setup>
import { computed, onBeforeUnmount, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { cancelAiGeneration, deleteAssessmentProblem, generateAiProblem } from "@/api/kechuang/modules/oj";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { MagicStick } from "@element-plus/icons-vue";
const props = defineProps({
  modelValue: { default: void 0 },
  prefillTopic: { default: "" },
  prefillDifficulty: { default: "MEDIUM" },
  prefillCategory: { default: "" }
});
const emit = defineEmits(["update:modelValue", "generated"]);
const difficultyOptions = [
  { label: "\u7B80\u5355", value: "EASY" },
  { label: "\u4E2D\u7B49", value: "MEDIUM" },
  { label: "\u56F0\u96BE", value: "HARD" }
];
const topic = ref("");
const difficulty = ref("MEDIUM");
const category = ref("");
const generating = ref(false);
const elapsedSeconds = ref(0);
const requestId = ref("");
const cancelled = ref(false);
let elapsedTimer = null;
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit("update:modelValue", value)
});
const canSubmit = computed(() => !generating.value && topic.value.trim().length > 0);
watch(
  () => props.modelValue,
  (open) => {
    if (!open) return;
    topic.value = props.prefillTopic ?? "";
    difficulty.value = props.prefillDifficulty ?? "MEDIUM";
    category.value = props.prefillCategory ?? "";
  },
  // 组件可能带着 modelValue=true 挂载（题单入口直接打开），首帧也要应用预填值。
  { immediate: true }
);
function startElapsed() {
  elapsedSeconds.value = 0;
  stopElapsed();
  elapsedTimer = setInterval(() => {
    elapsedSeconds.value += 1;
  }, 1e3);
}
function stopElapsed() {
  if (elapsedTimer) {
    clearInterval(elapsedTimer);
    elapsedTimer = null;
  }
}
onBeforeUnmount(stopElapsed);
function generationErrorMessage(error) {
  if (error.code === "SERVICE_UNAVAILABLE" && /[\u4e00-\u9fa5]/.test(error.message)) {
    return error.message;
  }
  return describeError(error);
}
async function submit() {
  if (generating.value) return;
  const trimmedTopic = topic.value.trim();
  if (!trimmedTopic) {
    ElMessage.warning("\u8BF7\u5148\u586B\u5199\u77E5\u8BC6\u70B9");
    return;
  }
  requestId.value = crypto.randomUUID();
  cancelled.value = false;
  generating.value = true;
  startElapsed();
  try {
    const result = await generateAiProblem({
      topic: trimmedTopic,
      difficulty: difficulty.value,
      category: category.value.trim() || null,
      requestId: requestId.value
    });
    stopElapsed();
    if (cancelled.value) {
      await askKeepGenerated(result);
      return;
    }
    ElMessage.success(`\u5DF2\u751F\u6210\u300A${result.problem.title}\u300B\uFF0C${result.testCases.length} \u4E2A\u6D4B\u8BD5\u70B9\u5168\u90E8\u81EA\u6D4B\u901A\u8FC7`);
    visible.value = false;
    emit("generated", result.problem.id);
  } catch (error) {
    const apiError = toApiError(error);
    if (!cancelled.value) ElMessage.error(generationErrorMessage(apiError));
  } finally {
    stopElapsed();
    generating.value = false;
  }
}
function cancel() {
  if (!generating.value) {
    visible.value = false;
    return;
  }
  cancelled.value = true;
  generating.value = false;
  stopElapsed();
  visible.value = false;
  if (requestId.value) void cancelAiGeneration(requestId.value).catch(() => void 0);
  ElMessage.info("\u5DF2\u53D6\u6D88\u751F\u6210\uFF0C\u672C\u6B21\u4E0D\u4F1A\u4FDD\u5B58\u9898\u76EE");
}
async function askKeepGenerated(result) {
  const keep = await ElMessageBox.confirm(
    `\u300A${result.problem.title}\u300B\u5DF2\u7ECF\u751F\u6210\u597D\u4E86\uFF0C\u8981\u4FDD\u7559\u5728\u9898\u5E93\u91CC\u5417\uFF1F`,
    "\u9898\u76EE\u5DF2\u751F\u6210",
    {
      type: "warning",
      confirmButtonText: "\u4FDD\u7559",
      cancelButtonText: "\u4E0D\u4FDD\u7559\uFF0C\u5220\u9664"
    }
  ).then(() => true).catch(() => false);
  if (keep) {
    ElMessage.success("\u5DF2\u4FDD\u7559\uFF0C\u53EF\u5728\u300C\u6211\u7684\u9898\u5E93\u300D\u91CC\u67E5\u770B");
    emit("generated", result.problem.id);
    return;
  }
  try {
    await deleteAssessmentProblem(
      result.problem.id,
      { version: result.problem.version },
      newIdempotencyKey()
    );
    ElMessage.info("\u5DF2\u5220\u9664\u8FD9\u6B21\u751F\u6210\u7684\u9898\u76EE");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
function handleBeforeClose(done) {
  if (generating.value) {
    cancel();
    return;
  }
  done();
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="AI 出题"
    width="560px"
    :close-on-click-modal="false"
    :before-close="handleBeforeClose"
  >
    <el-alert
      class="ai__notice"
      type="info"
      :closable="false"
      show-icon
      title="生成需要约 1 分钟"
      description="服务端会用参考解法把测试点逐点真跑一遍，全部通过才发布到你的题库；每人 10 分钟最多生成 6 道。"
    />

    <el-form label-width="72px" :disabled="generating">
      <el-form-item label="知识点" required>
        <el-input
          v-model="topic"
          data-test="ai-topic"
          maxlength="60"
          show-word-limit
          placeholder="例如：动态规划、二叉树、滑动窗口"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item label="难度">
        <el-radio-group v-model="difficulty" data-test="ai-difficulty">
          <el-radio v-for="item in difficultyOptions" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="题型">
        <el-input
          v-model="category"
          data-test="ai-category"
          maxlength="40"
          placeholder="选填，例如：数组、字符串、链表"
        />
      </el-form-item>
    </el-form>

    <div v-if="generating" class="ai__progress" data-test="ai-progress">
      <el-icon class="is-loading"><MagicStick /></el-icon>
      <span>正在生成并自测，已等待 {{ elapsedSeconds }} 秒；点「取消」可放弃这次生成，不会存题。</span>
    </div>

    <template #footer>
      <el-button data-test="ai-cancel" @click="cancel">取消</el-button>
      <el-button
        data-test="ai-submit"
        type="primary"
        :icon="MagicStick"
        :loading="generating"
        :disabled="!canSubmit"
        @click="submit"
      >
        {{ generating ? '生成中' : '生成' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.ai__notice {
  margin-bottom: 16px;
}

.ai__progress {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--el-color-primary);
  font-size: 13px;
}
</style>
