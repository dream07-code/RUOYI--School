<script setup>
import { ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { getSubmissionCode } from "@/api/kechuang/modules/oj";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { languageLabel } from "@/components/kechuang/ojMeta";
const props = defineProps(["modelValue", "submissionId"]);
const emit = defineEmits(["update:modelValue"]);
const code = ref("");
const language = ref("cpp");
const loading = ref(false);
watch(
  () => [props.modelValue, props.submissionId],
  async ([visible, id]) => {
    if (!visible || !id) return;
    loading.value = true;
    try {
      const data = await getSubmissionCode(id);
      code.value = data.code;
      language.value = data.language;
    } catch (error) {
      ElMessage.error(describeError(toApiError(error)));
    } finally {
      loading.value = false;
    }
  },
  { immediate: true }
);
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="提交代码"
    width="900px"
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="submission-code">
      <div class="submission-code__toolbar">
        <el-tag effect="plain">{{ languageLabel(language) }}</el-tag>
        <span class="submission-code__hint">只读查看，用于人工评分</span>
      </div>
      <CodeEditor :model-value="code" :language="language" readonly height="460px" />
    </div>
  </el-dialog>
</template>

<style scoped>
.submission-code__toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.submission-code__hint {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
