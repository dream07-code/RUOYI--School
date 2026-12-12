<script setup>
import { computed, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { createQuizQuestion } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
import {
  readQuizImportFile
} from "@/utils/kechuang/quizImport";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { Upload } from "@element-plus/icons-vue";
const props = defineProps(["modelValue"]);
const emit = defineEmits(["update:modelValue", "imported"]);
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit("update:modelValue", value)
});
const fileInput = ref();
const fileName = ref("");
const rows = ref([]);
const importing = ref(false);
const imported = ref(false);
const stats = computed(() => ({
  ok: rows.value.filter((r) => r.result === "ok").length,
  fail: rows.value.filter((r) => r.result === "fail").length,
  pending: rows.value.filter((r) => r.payload !== null && r.result === null).length,
  invalid: rows.value.filter((r) => r.error !== null).length
}));
const canImport = computed(() => !importing.value && !imported.value && stats.value.pending > 0);
watch(visible, (open) => {
  if (open) reset();
});
function reset() {
  fileName.value = "";
  rows.value = [];
  importing.value = false;
  imported.value = false;
}
function chooseFile() {
  fileInput.value?.click();
}
async function onFileChange(event) {
  const input = event.target;
  const file = input.files?.[0];
  input.value = "";
  if (!file) return;
  try {
    const parsed = await readQuizImportFile(file);
    if (parsed.length === 0) {
      ElMessage.warning("\u6CA1\u6709\u89E3\u6790\u5230\u4EFB\u4F55\u6570\u636E\u884C\uFF0C\u8BF7\u786E\u8BA4\u8868\u683C\u7ED3\u6784");
      return;
    }
    fileName.value = file.name;
    rows.value = parsed.map((row) => ({ ...row, result: null, failReason: null }));
    imported.value = false;
    ElMessage.success(`\u5DF2\u89E3\u6790 ${parsed.length} \u884C\uFF0C\u8BF7\u6838\u5BF9\u540E\u70B9\u51FB\u5F00\u59CB\u5BFC\u5165`);
  } catch {
    ElMessage.error("\u6587\u4EF6\u89E3\u6790\u5931\u8D25\uFF0C\u8BF7\u4F7F\u7528\u6A21\u677F\u751F\u6210\u7684 .xlsx \u6587\u4EF6");
  }
}
async function runImport() {
  if (!canImport.value) return;
  importing.value = true;
  for (const row of rows.value) {
    if (!row.payload) continue;
    try {
      await createQuizQuestion(row.payload, newIdempotencyKey());
      row.result = "ok";
    } catch (error) {
      row.result = "fail";
      row.failReason = describeError(toApiError(error));
    }
  }
  importing.value = false;
  imported.value = true;
  if (stats.value.ok > 0) {
    ElMessage.success(`\u5BFC\u5165\u5B8C\u6210\uFF1A\u6210\u529F ${stats.value.ok} \u884C`);
    emit("imported");
  } else {
    ElMessage.error("\u5168\u90E8\u884C\u5BFC\u5165\u5931\u8D25\uFF0C\u8BF7\u68C0\u67E5\u540E\u91CD\u8BD5");
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="批量导入客观题" width="760px">
    <el-alert type="info" :closable="false" class="hint">
      <p>模板列：题型（单选/多选/判断/填空）、题干、选项A–F、答案、解析、标签。</p>
      <p>单选答案填单个字母；多选填字母串如 ABD；判断填 对 或 错；填空多个备选用 | 分隔。坏行不会影响其他行。</p>
    </el-alert>

    <div class="actions">
      <el-button @click="downloadQuizImportTemplate">下载模板</el-button>
      <input ref="fileInput" type="file" accept=".xlsx" class="hidden-input" @change="onFileChange" />
      <el-button type="primary" :icon="Upload" @click="chooseFile">选择文件</el-button>
      <span v-if="fileName" class="file-name">{{ fileName }}</span>
    </div>

    <el-table v-if="rows.length" :data="rows" max-height="360" row-key="line">
      <el-table-column prop="line" label="行" width="60" />
      <el-table-column label="题型" width="80">
        <template #default="{ row }">
          {{ row.payload ? QUIZ_TYPE_META[row.payload.type as keyof typeof QUIZ_TYPE_META].label : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="payload.stem" label="题干" min-width="220" show-overflow-tooltip>
        <template #default="{ row }">{{ row.payload?.stem ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="结果" width="150">
        <template #default="{ row }">
          <span v-if="row.error" class="invalid">{{ row.error }}</span>
          <span v-else-if="row.result === 'ok'" class="ok">成功</span>
          <span v-else-if="row.result === 'fail'" class="invalid">失败：{{ row.failReason }}</span>
          <span v-else class="pending">待导入</span>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="rows.length && imported" class="summary">
      成功 {{ stats.ok }} / 失败 {{ stats.fail + stats.invalid }}（含 {{ stats.invalid }} 行校验未过）
    </div>

    <template #footer>
      <el-button :disabled="importing" @click="visible = false">关闭</el-button>
      <el-button
        data-test="start-import"
        type="primary"
        :loading="importing"
        :disabled="!canImport"
        @click="runImport"
      >
        开始导入
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.hint {
  margin-bottom: 12px;
}

.hint p {
  margin: 0;
  line-height: 1.7;
}

.actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.hidden-input {
  display: none;
}

.file-name {
  color: var(--el-text-color-secondary);
}

.ok {
  color: var(--el-color-success);
}

.invalid {
  color: var(--el-color-danger);
}

.pending {
  color: var(--el-text-color-secondary);
}

.summary {
  margin-top: 12px;
  color: var(--el-text-color-regular);
}
</style>
