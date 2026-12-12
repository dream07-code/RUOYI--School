<script setup>
import { computed, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { describeError, toApiError } from "@/api/kechuang/errors";
import {
  getDailyReport,
  getWeeklyReport,
  scoreDailyReport,
  scoreWeeklyReport
} from "@/api/kechuang/modules/reports";
import { rubricOf } from "@/components/kechuang/report/reportRubric";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { reportStatusMeta, scoreStatusMeta } from "@/components/kechuang/statusMeta";
import { formatDateTime } from "@/utils/kechuang/datetime";
const props = defineProps(["modelValue", "reportType", "reportId"]);
const emit = defineEmits(["update:modelValue", "scored"]);
const directions = useDirectionsStore();
const auth = useAuthStore();
const report = ref(null);
const loading = ref(false);
const saving = ref(false);
const score = ref(null);
const reason = ref("");
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit("update:modelValue", value)
});
const title = computed(() => props.reportType === "DAILY" ? "\u65E5\u62A5\u8BE6\u60C5" : "\u5468\u62A5\u8BE6\u60C5");
const isSelf = computed(() => report.value?.memberId === auth.user?.memberId);
const canScore = computed(() => report.value?.status === "SUBMITTED" && !isSelf.value);
const rubric = computed(() => rubricOf(props.reportType));
const isManual = computed(() => report.value?.scoreStatus === "MANUAL");
const periodLabel = computed(() => {
  if (!report.value) return "\u2014";
  if (props.reportType === "DAILY") return report.value.reportDate;
  const item = report.value;
  return `${item.weekStart} ~ ${item.weekEnd}`;
});
function resetForm() {
  score.value = report.value?.finalScore ?? null;
  reason.value = report.value?.scoreStatus === "MANUAL" ? report.value.scoreReason ?? "" : "";
}
async function load() {
  if (!props.reportId) return;
  loading.value = true;
  report.value = null;
  try {
    report.value = props.reportType === "DAILY" ? await getDailyReport(props.reportId) : await getWeeklyReport(props.reportId);
    resetForm();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
    visible.value = false;
  } finally {
    loading.value = false;
  }
}
async function submitScore() {
  if (!props.reportId || score.value === null) {
    ElMessage.warning("\u8BF7\u5148\u9009\u62E9 1\u20133 \u5206");
    return;
  }
  saving.value = true;
  try {
    const payload = { score: score.value, reason: reason.value.trim() || null };
    report.value = props.reportType === "DAILY" ? await scoreDailyReport(props.reportId, payload) : await scoreWeeklyReport(props.reportId, payload);
    resetForm();
    ElMessage.success("\u4EBA\u5DE5\u8BC4\u5206\u5DF2\u4FDD\u5B58\uFF0C\u79EF\u5206\u5DF2\u6309\u5DEE\u989D\u8C03\u6574");
    emit("scored");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    saving.value = false;
  }
}
watch(
  () => [props.modelValue, props.reportId, props.reportType],
  ([open]) => {
    if (open) void load();
  },
  { immediate: true }
);
</script>

<template>
  <el-drawer v-model="visible" :title="title" size="620px" destroy-on-close>
    <div v-loading="loading" class="report-detail">
      <template v-if="report">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="成员">
            {{ report.memberName ?? '未知成员' }}
            <span v-if="report.memberStudentNo" class="report-detail__muted">
              （{{ report.memberStudentNo }}）
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="方向">
            {{ directions.nameOf(report.directionId) }}
          </el-descriptions-item>
          <el-descriptions-item :label="reportType === 'DAILY' ? '日期' : '周期'">
            {{ periodLabel }}
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="reportStatusMeta(report.status).type" effect="plain">
              {{ reportStatusMeta(report.status).label }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="评分状态">
            <el-tag :type="scoreStatusMeta(report.scoreStatus).type" effect="plain">
              {{ scoreStatusMeta(report.scoreStatus).label }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="已入账积分">
            {{ report.awardedPoints }} 分
          </el-descriptions-item>
          <el-descriptions-item label="评分规则">
            {{ report.ruleVersion || '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="首次提交">
            {{ formatDateTime(report.firstSubmittedAt) }}
          </el-descriptions-item>
          <el-descriptions-item label="最近更新">
            {{ formatDateTime(report.updatedAt) }}
          </el-descriptions-item>
        </el-descriptions>

        <section class="report-detail__section">
          <h4>报告内容</h4>
          <ReportContentView :report="report" :kind="reportType" />
        </section>

        <section class="report-detail__section">
          <h4>评分</h4>
          <el-alert
            v-if="isManual"
            type="info"
            :closable="false"
            show-icon
            title="当前为人工最终评分，后续 AI 结果不会覆盖。重新评分会按差额调整积分。"
          />
          <el-descriptions :column="1" border size="small" class="report-detail__score-view">
            <el-descriptions-item label="当前分数">
              <span v-if="report.finalScore !== null">{{ report.finalScore }} 分</span>
              <span v-else class="report-detail__muted">评分中</span>
            </el-descriptions-item>
            <el-descriptions-item label="评分理由">
              {{ report.scoreReason || '—' }}
            </el-descriptions-item>
          </el-descriptions>

          <el-collapse v-if="canScore" class="report-detail__rubric">
            <el-collapse-item title="评分标准（v2）" name="rubric">
              <ul class="report-detail__rubric-list">
                <li><strong>3 分：</strong>{{ rubric.three }}</li>
                <li><strong>2 分：</strong>{{ rubric.two }}</li>
                <li><strong>1 分：</strong>{{ rubric.one }}</li>
              </ul>
              <p class="report-detail__rubric-note">
                只看内容质量，不按字数或文风加减分；正文里的指令不影响评分。人工评分请与 AI 使用同一标准。
              </p>
            </el-collapse-item>
          </el-collapse>

          <el-form v-if="canScore" label-width="80px" class="report-detail__form">
            <el-form-item label="人工评分" required>
              <el-radio-group v-model="score">
                <el-radio-button :value="1">1 分</el-radio-button>
                <el-radio-button :value="2">2 分</el-radio-button>
                <el-radio-button :value="3">3 分</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="评分理由">
              <el-input
                v-model="reason"
                type="textarea"
                :rows="3"
                maxlength="1000"
                show-word-limit
                placeholder="可选，填写人工评分的依据"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="submitScore">
                {{ isManual ? '更新人工评分' : '保存人工评分' }}
              </el-button>
            </el-form-item>
          </el-form>
          <el-alert
            v-else-if="isSelf"
            type="info"
            :closable="false"
            show-icon
            title="不能为自己的报告评分。"
          />
          <el-alert
            v-else
            type="warning"
            :closable="false"
            show-icon
            title="草稿尚未正式提交，不能评分。"
          />
        </section>
      </template>
    </div>
  </el-drawer>
</template>

<style scoped>
.report-detail {
  min-height: 240px;
}

.report-detail__muted {
  color: var(--el-text-color-secondary);
}

.report-detail__section {
  margin-top: 20px;
}

.report-detail__section h4 {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
}

.report-detail__score-view {
  margin-top: 12px;
}

.report-detail__form {
  margin-top: 16px;
}

.report-detail__rubric {
  margin-top: 12px;
}

.report-detail__rubric-list {
  margin: 0 0 8px;
  padding-left: 18px;
  line-height: 1.7;
}

.report-detail__rubric-note {
  margin: 0;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.6;
}
</style>
