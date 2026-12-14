<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  createDailyReport,
  getDailyReport,
  submitDailyReport,
  updateDailyReport
} from "@/api/kechuang/modules/reports";
import { describeError, toApiError } from "@/api/kechuang/errors";
import {
  buildCreateDailyReportPayload,
  buildUpdateDailyReportPayload,
  validateDailyReportForm
} from "@/views/kechuang/member/dailyReportPayload";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import ReportImageUploader from "@/components/kechuang/ReportImageUploader.vue";
const route = useRoute();
const router = useRouter();
const reportId = computed(() => typeof route.params.reportId === "string" ? route.params.reportId : null);
const isNew = computed(() => reportId.value === null);
const report = ref(null);
const loading = ref(false);
const saving = ref(false);
const submitting = ref(false);
const formRef = ref();
const form = reactive({
  learningContent: "",
  gains: "",
  problems: "",
  images: []
});
const IMAGE_ANCHORS = [
  { value: "learningContent", label: "\u653E\u5728\u300C\u5B66\u4E60\u5185\u5BB9\u300D\u540E" },
  { value: "gains", label: "\u653E\u5728\u300C\u6536\u83B7\u300D\u540E" },
  { value: "problems", label: "\u653E\u5728\u300C\u95EE\u9898\u300D\u540E" },
  { value: "end", label: "\u653E\u5728\u6587\u672B" }
];
const rules = {
  learningContent: [{ required: true, message: "\u8BF7\u8F93\u5165\u5B66\u4E60\u5185\u5BB9", trigger: "blur" }]
};
const editable = computed(() => isNew.value ? true : report.value?.editable ?? false);
async function validateForm() {
  const errors = validateDailyReportForm(form);
  const firstError = errors.learningContent ?? errors.gains ?? errors.problems;
  if (firstError) {
    ElMessage.warning(firstError);
    return false;
  }
  return await formRef.value?.validate().catch(() => false) ?? false;
}
async function load() {
  if (isNew.value) return;
  loading.value = true;
  try {
    const loaded = await getDailyReport(reportId.value);
    report.value = loaded;
    form.learningContent = loaded.learningContent;
    form.gains = loaded.gains ?? "";
    form.problems = loaded.problems ?? "";
    form.images = loaded.images ?? [];
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
const editKey = newIdempotencyKey();
async function saveDraft() {
  if (!editable.value || !await validateForm()) return;
  saving.value = true;
  try {
    if (isNew.value) {
      const created = await createDailyReport(buildCreateDailyReportPayload(form), editKey);
      report.value = created;
      ElMessage.success("\u8349\u7A3F\u5DF2\u4FDD\u5B58");
      await router.replace({ name: "daily-report-detail", params: { reportId: created.id } });
      return;
    }
    const updated = await updateDailyReport(
      reportId.value,
      buildUpdateDailyReportPayload(report.value.version, form)
    );
    report.value = updated;
    ElMessage.success("\u5DF2\u4FDD\u5B58");
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict && !isNew.value) {
      await load();
      ElMessage.warning("\u62A5\u544A\u5DF2\u88AB\u5176\u4ED6\u64CD\u4F5C\u66F4\u65B0\uFF0C\u5DF2\u4E3A\u4F60\u5237\u65B0\u5230\u6700\u65B0\u7248\u672C\uFF0C\u8BF7\u786E\u8BA4\u540E\u518D\u4FDD\u5B58");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    saving.value = false;
  }
}
async function submit() {
  if (isNew.value) {
    ElMessage.warning("\u8BF7\u5148\u4FDD\u5B58\u8349\u7A3F\u518D\u63D0\u4EA4");
    return;
  }
  if (!await validateForm()) return;
  try {
    await ElMessageBox.confirm(
      "\u63D0\u4EA4\u540E\u5C06\u5165\u8D26\u4FDD\u5E95\u79EF\u5206\u5E76\u5F00\u59CB\u8BC4\u5206\uFF1B\u8BC4\u5206\u5B8C\u6210\u524D\u79EF\u5206\u53EF\u80FD\u7EE7\u7EED\u53D8\u52A8\u3002",
      "\u786E\u8BA4\u6B63\u5F0F\u63D0\u4EA4\uFF1F",
      { confirmButtonText: "\u63D0\u4EA4", cancelButtonText: "\u518D\u60F3\u60F3", type: "warning" }
    );
  } catch {
    return;
  }
  submitting.value = true;
  try {
    const updated = await updateDailyReport(
      reportId.value,
      buildUpdateDailyReportPayload(report.value.version, form)
    );
    report.value = updated;
    report.value = await submitDailyReport(
      reportId.value,
      updated.version,
      newIdempotencyKey()
    );
    form.learningContent = report.value.learningContent;
    form.gains = report.value.gains ?? "";
    form.problems = report.value.problems ?? "";
    form.images = report.value.images ?? [];
    ElMessage.success("\u5DF2\u6B63\u5F0F\u63D0\u4EA4\uFF0C\u4FDD\u5E95\u79EF\u5206\u5DF2\u5165\u8D26\uFF0C\u8BC4\u5206\u6392\u961F\u4E2D");
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u62A5\u544A\u5DF2\u88AB\u5176\u4ED6\u64CD\u4F5C\u66F4\u65B0\uFF0C\u5DF2\u4E3A\u4F60\u5237\u65B0\uFF0C\u8BF7\u786E\u8BA4\u540E\u518D\u63D0\u4EA4");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    submitting.value = false;
  }
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <div class="report__header">
        <span>{{ isNew ? '写日报' : `日报 · ${report?.reportDate ?? ''}` }}</span>
        <template v-if="report">
          <el-tag :type="REPORT_STATUS_META[report.status].type" effect="plain">
            {{ REPORT_STATUS_META[report.status].label }}
          </el-tag>
          <el-tag :type="SCORE_STATUS_META[report.scoreStatus].type" effect="plain">
            {{ SCORE_STATUS_META[report.scoreStatus].label }}
          </el-tag>
        </template>
      </div>
    </template>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="学习内容（必填）" prop="learningContent">
        <el-input
          v-model="form.learningContent"
          type="textarea"
          :rows="5"
          :disabled="!editable"
          maxlength="10000"
          show-word-limit
          placeholder="今天学习了什么？"
          data-test="learning-content"
        />
      </el-form-item>

      <el-form-item label="收获（选填）">
        <el-input
          v-model="form.gains"
          type="textarea"
          :rows="4"
          :disabled="!editable"
          maxlength="10000"
          show-word-limit
          placeholder="理解了什么，有哪些收获？"
          data-test="gains"
        />
      </el-form-item>

      <el-form-item label="遇到的问题（选填）">
        <el-input
          v-model="form.problems"
          type="textarea"
          :rows="3"
          :disabled="!editable"
          maxlength="5000"
          show-word-limit
          placeholder="还有哪些问题需要继续解决？"
          data-test="problems"
        />
      </el-form-item>

      <el-form-item label="笔记图片（选填）">
        <ReportImageUploader
          :model-value="form.images ?? []"
          :anchors="IMAGE_ANCHORS"
          :disabled="!editable"
          @update:model-value="(next) => (form.images = next)"
        />
      </el-form-item>

      <template v-if="report">
        <el-descriptions :column="4" border size="small">
          <el-descriptions-item label="报告日期">{{ report.reportDate }}</el-descriptions-item>
          <el-descriptions-item label="保底积分">{{ report.awardedPoints }}</el-descriptions-item>
          <el-descriptions-item label="最终评分">
            {{ report.finalScore !== null ? `${report.finalScore} 分` : SCORE_STATUS_META[report.scoreStatus].label }}
          </el-descriptions-item>
          <el-descriptions-item label="评分说明">{{ report.scoreReason ?? '—' }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <div class="report__actions">
        <el-button :loading="saving" :disabled="!editable" data-test="save-draft" @click="saveDraft">
          {{ isNew ? '保存草稿' : '保存修改' }}
        </el-button>
        <el-button
          v-if="!isNew && report?.status !== 'SUBMITTED'"
          type="primary"
          :loading="submitting"
          data-test="submit-report"
          @click="submit"
        >
          正式提交
        </el-button>
        <el-button @click="router.back()">返回</el-button>
      </div>
    </el-form>
  </el-card>
</template>

<style scoped>
.report__header {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.report__actions {
  display: flex;
  gap: 0.75rem;
  margin-top: 1rem;
}
</style>
