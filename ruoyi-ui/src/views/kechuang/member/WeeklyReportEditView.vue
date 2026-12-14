<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  createWeeklyReport,
  getWeeklyReport,
  submitWeeklyReport,
  updateWeeklyReport
} from "@/api/kechuang/modules/reports";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { isWeekStart, parseLinkLines } from "./weeklyReportForm";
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
  weekStart: "",
  summary: "",
  achievements: "",
  reflections: "",
  nextWeekPlan: "",
  linksText: "",
  images: []
});
const IMAGE_ANCHORS = [
  { value: "summary", label: "\u653E\u5728\u300C\u603B\u7ED3\u300D\u540E" },
  { value: "achievements", label: "\u653E\u5728\u300C\u6210\u679C\u300D\u540E" },
  { value: "reflections", label: "\u653E\u5728\u300C\u53CD\u601D\u300D\u540E" },
  { value: "nextWeekPlan", label: "\u653E\u5728\u300C\u4E0B\u5468\u8BA1\u5212\u300D\u540E" },
  { value: "end", label: "\u653E\u5728\u6587\u672B" }
];
const rules = {
  weekStart: [
    { required: true, message: "\u8BF7\u9009\u62E9\u5468", trigger: "change" },
    {
      // 后端只认周一；组件层已经禁用其他星期，这里挡住手输的日期。
      validator: (_rule, value, callback) => isWeekStart(value) ? callback() : callback(new Error("\u5468\u5F00\u59CB\u5FC5\u987B\u662F\u5468\u4E00")),
      trigger: "change"
    }
  ],
  linksText: [
    {
      validator: (_rule, value, callback) => {
        const { invalidLines, tooMany } = parseLinkLines(value ?? "");
        if (invalidLines.length) {
          return callback(new Error(`\u7B2C ${invalidLines.join("\u3001")} \u884C\u4E0D\u662F\u6709\u6548\u94FE\u63A5\uFF0C\u9700\u4EE5 http:// \u6216 https:// \u5F00\u5934`));
        }
        if (tooMany) return callback(new Error("\u6700\u591A\u586B\u5199 10 \u6761\u94FE\u63A5"));
        return callback();
      },
      trigger: "blur"
    }
  ]
};
function notMonday(date) {
  return date.getDay() !== 1;
}
const editable = computed(() => isNew.value ? true : report.value?.editable ?? false);
function thisWeekMonday() {
  const d = new Date(Date.now() + 8 * 36e5);
  const day = d.getUTCDay();
  const diff = day === 0 ? -6 : 1 - day;
  d.setUTCDate(d.getUTCDate() + diff);
  return d.toISOString().slice(0, 10);
}
async function load() {
  if (isNew.value) {
    form.weekStart = thisWeekMonday();
    return;
  }
  loading.value = true;
  try {
    const r = await getWeeklyReport(reportId.value);
    report.value = r;
    form.weekStart = r.weekStart;
    form.summary = r.summary;
    form.achievements = r.achievements;
    form.reflections = r.reflections ?? "";
    form.nextWeekPlan = r.nextWeekPlan ?? "";
    form.linksText = r.links.join("\n");
    form.images = r.images ?? [];
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function validateForm() {
  const { links, invalidLines, tooMany } = parseLinkLines(form.linksText);
  if (invalidLines.length) {
    ElMessage.warning(`\u7B2C ${invalidLines.join("\u3001")} \u884C\u4E0D\u662F\u6709\u6548\u94FE\u63A5\uFF0C\u9700\u4EE5 http:// \u6216 https:// \u5F00\u5934`);
    return null;
  }
  if (tooMany) {
    ElMessage.warning("\u6700\u591A\u586B\u5199 10 \u6761\u94FE\u63A5");
    return null;
  }
  if (!isWeekStart(form.weekStart)) {
    ElMessage.warning("\u5468\u5F00\u59CB\u5FC5\u987B\u662F\u5468\u4E00");
    return null;
  }
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return null;
  return links;
}
const editKey = newIdempotencyKey();
async function saveDraft() {
  const links = await validateForm();
  if (!links) return;
  saving.value = true;
  try {
    const payload = {
      summary: form.summary,
      achievements: form.achievements,
      reflections: form.reflections || null,
      nextWeekPlan: form.nextWeekPlan || null,
      links,
      images: form.images
    };
    if (isNew.value) {
      const created = await createWeeklyReport({ weekStart: form.weekStart, ...payload }, editKey);
      report.value = created;
      ElMessage.success("\u8349\u7A3F\u5DF2\u4FDD\u5B58");
      await router.replace({ name: "weekly-report-detail", params: { reportId: created.id } });
    } else {
      const updated = await updateWeeklyReport(reportId.value, {
        version: report.value.version,
        ...payload
      });
      report.value = updated;
      ElMessage.success("\u5DF2\u4FDD\u5B58");
    }
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict && !isNew.value) {
      await load();
      ElMessage.warning("\u62A5\u544A\u5DF2\u88AB\u5176\u4ED6\u64CD\u4F5C\u66F4\u65B0\uFF0C\u5DF2\u4E3A\u4F60\u5237\u65B0\u5230\u6700\u65B0\u7248\u672C\uFF0C\u8BF7\u786E\u8BA4\u540E\u518D\u63D0\u4EA4");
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
  if (!form.summary.trim() || !form.achievements.trim()) {
    ElMessage.warning("\u63D0\u4EA4\u524D\u8BF7\u586B\u5199\u300C\u603B\u7ED3\u300D\u4E0E\u300C\u6210\u679C\u300D");
    return;
  }
  const links = await validateForm();
  if (!links) return;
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
    const updated = await updateWeeklyReport(reportId.value, {
      version: report.value.version,
      summary: form.summary,
      achievements: form.achievements,
      reflections: form.reflections || null,
      nextWeekPlan: form.nextWeekPlan || null,
      links,
      images: form.images
    });
    report.value = updated;
    const submitted = await submitWeeklyReport(
      reportId.value,
      updated.version,
      newIdempotencyKey()
    );
    report.value = submitted;
    form.summary = submitted.summary;
    form.achievements = submitted.achievements;
    form.images = submitted.images ?? [];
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
        <span>{{ isNew ? '写周报' : `周报 · ${report?.weekStart ?? ''} 至 ${report?.weekEnd ?? ''}` }}</span>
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
      <el-form-item label="周开始（必须是周一）" prop="weekStart" data-test="week-start">
        <el-date-picker
          v-model="form.weekStart"
          type="date"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          :clearable="false"
          :disabled="!isNew"
          :disabled-date="notMonday"
          placeholder="选择周一"
        />
        <div class="report__tip">每成员每周最多一份周报（含草稿），只能选周一。</div>
      </el-form-item>

      <el-form-item label="总结（提交必填）" prop="summary">
        <el-input
          v-model="form.summary"
          type="textarea"
          :rows="4"
          :disabled="!editable"
          maxlength="10000"
          show-word-limit
          data-test="summary"
        />
      </el-form-item>

      <el-form-item label="成果（提交必填）" prop="achievements">
        <el-input
          v-model="form.achievements"
          type="textarea"
          :rows="3"
          :disabled="!editable"
          maxlength="10000"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="反思">
        <el-input
          v-model="form.reflections"
          type="textarea"
          :rows="2"
          :disabled="!editable"
          maxlength="5000"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="下周计划">
        <el-input
          v-model="form.nextWeekPlan"
          type="textarea"
          :rows="2"
          :disabled="!editable"
          maxlength="5000"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="相关链接（每行一个，需以 http:// 或 https:// 开头）" prop="linksText" data-test="links">
        <el-input
          v-model="form.linksText"
          type="textarea"
          :rows="2"
          :disabled="!editable"
          maxlength="6000"
        />
      </el-form-item>

      <el-form-item label="笔记图片（选填）">
        <ReportImageUploader v-model="form.images" :anchors="IMAGE_ANCHORS" :disabled="!editable" />
      </el-form-item>

      <template v-if="report">
        <el-descriptions :column="3" border size="small">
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

.report__tip {
  color: var(--el-text-color-secondary);
  font-size: 0.75rem;
}

.report__actions {
  margin-top: 1rem;
  display: flex;
  gap: 0.75rem;
}
</style>
