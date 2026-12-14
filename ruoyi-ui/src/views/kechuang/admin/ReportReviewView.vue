<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { describeError, toApiError } from "@/api/kechuang/errors";
import {
  getDailyReport,
  getWeeklyReport,
  listDailyReports,
  listWeeklyReports,
  scoreDailyReport,
  scoreWeeklyReport
} from "@/api/kechuang/modules/reports";
import { rubricOf } from "@/components/kechuang/report/reportRubric";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { formatDateTime } from "@/utils/kechuang/datetime";
import ReportContentView from "@/components/kechuang/report/ReportContentView.vue";
const props = defineProps(["reportType"]);
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const directions = useDirectionsStore();
const QUEUE_SIZE = 200;
const STUDENT_REPORT_SIZE = 100;
const queue = ref([]);
const detail = ref(null);
const studentReports = ref([]);
const loadingQueue = ref(false);
const loadingDetail = ref(false);
const saving = ref(false);
const score = ref(null);
const reason = ref("");
const kindLabel = computed(() => props.reportType === "DAILY" ? "\u65E5\u62A5" : "\u5468\u62A5");
const rubric = computed(() => rubricOf(props.reportType));
const routeName = computed(
  () => props.reportType === "DAILY" ? "admin-daily-report-review" : "admin-weekly-report-review"
);
const directionFilter = computed(
  () => typeof route.query.directionId === "string" ? route.query.directionId : void 0
);
const isSelf = computed(
  () => detail.value !== null && detail.value.memberId === auth.user?.memberId
);
const canScore = computed(() => detail.value?.status === "SUBMITTED" && !isSelf.value);
function periodOf(report) {
  if (props.reportType === "DAILY") return report.reportDate;
  const weekly = report;
  return `${weekly.weekStart} ~ ${weekly.weekEnd}`;
}
function startOf(report) {
  return props.reportType === "DAILY" ? report.reportDate : report.weekStart;
}
function orderQueue(items) {
  const pending = items.filter((item) => item.scoreStatus !== "MANUAL");
  const done = items.filter((item) => item.scoreStatus === "MANUAL");
  return [...pending, ...done];
}
const pendingCount = computed(() => queue.value.filter((item) => item.scoreStatus !== "MANUAL").length);
const currentIndex = computed(
  () => detail.value === null ? -1 : queue.value.findIndex((item) => item.id === detail.value?.id)
);
const studentStats = computed(() => {
  const scored = studentReports.value.filter((item) => item.finalScore !== null);
  const reviewed = studentReports.value.filter((item) => item.scoreStatus === "MANUAL");
  const sum = scored.reduce((acc, item) => acc + (item.finalScore ?? 0), 0);
  return {
    total: studentReports.value.length,
    reviewed: reviewed.length,
    average: scored.length ? (sum / scored.length).toFixed(1) : "\u2014",
    points: studentReports.value.reduce((acc, item) => acc + item.awardedPoints, 0)
  };
});
function fetchList(params) {
  return props.reportType === "DAILY" ? listDailyReports(params) : listWeeklyReports(params);
}
function fetchOne(id) {
  return props.reportType === "DAILY" ? getDailyReport(id) : getWeeklyReport(id);
}
function sendScore(id, payload) {
  return props.reportType === "DAILY" ? scoreDailyReport(id, payload) : scoreWeeklyReport(id, payload);
}
function patchLocal(updated) {
  detail.value = updated;
  queue.value = queue.value.map((item) => item.id === updated.id ? updated : item);
  studentReports.value = studentReports.value.map(
    (item) => item.id === updated.id ? updated : item
  );
}
async function loadStudentReports(memberId) {
  try {
    const page = await fetchList({
      page: 1,
      size: STUDENT_REPORT_SIZE,
      status: "SUBMITTED",
      memberId
    });
    studentReports.value = page.items;
  } catch (error) {
    studentReports.value = [];
    ElMessage.warning(describeError(toApiError(error)));
  }
}
async function select(id) {
  loadingDetail.value = true;
  try {
    const report = await fetchOne(id);
    detail.value = report;
    score.value = report.scoreStatus === "MANUAL" ? report.finalScore : null;
    reason.value = report.scoreStatus === "MANUAL" ? report.scoreReason ?? "" : "";
    await loadStudentReports(report.memberId);
    void router.replace({ name: routeName.value, query: { ...route.query, reportId: id } });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loadingDetail.value = false;
  }
}
async function loadQueue() {
  loadingQueue.value = true;
  try {
    const page = await fetchList({
      page: 1,
      size: QUEUE_SIZE,
      status: "SUBMITTED",
      directionId: directionFilter.value
    });
    queue.value = orderQueue(page.items);
    const wanted = typeof route.query.reportId === "string" ? route.query.reportId : null;
    const target = (wanted && queue.value.some((item) => item.id === wanted) ? wanted : null) ?? queue.value[0]?.id ?? null;
    if (target) await select(target);
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loadingQueue.value = false;
  }
}
function nextCandidate() {
  const from = Math.max(currentIndex.value, -1) + 1;
  const rest = queue.value.slice(from);
  return rest.find((item) => item.scoreStatus !== "MANUAL") ?? rest[0] ?? null;
}
async function goNext() {
  const next = nextCandidate();
  if (!next) {
    ElMessage.info("\u5DF2\u7ECF\u662F\u6700\u540E\u4E00\u6761\u4E86");
    return;
  }
  await select(next.id);
}
async function saveScore() {
  if (detail.value === null) return;
  if (score.value === null) {
    ElMessage.warning("\u8BF7\u5148\u9009\u62E9 1\u20133 \u5206");
    return;
  }
  saving.value = true;
  try {
    const updated = await sendScore(detail.value.id, {
      score: score.value,
      reason: reason.value.trim() || null
    });
    patchLocal(updated);
    ElMessage.success("\u8BC4\u5206\u5DF2\u4FDD\u5B58\uFF0C\u79EF\u5206\u5DF2\u6309\u5DEE\u989D\u8C03\u6574");
    if (nextCandidate()) await goNext();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    saving.value = false;
  }
}
function onRowClick(row) {
  if (row.id !== detail.value?.id) void select(row.id);
}
function backToManage() {
  void router.push({
    name: props.reportType === "DAILY" ? "admin-daily-reports" : "admin-weekly-reports"
  });
}
onMounted(async () => {
  await directions.ensureLoaded();
  await loadQueue();
});
watch(
  () => props.reportType,
  () => {
    queue.value = [];
    detail.value = null;
    studentReports.value = [];
    score.value = null;
    reason.value = "";
    void loadQueue();
  }
);
</script>

<template>
  <div class="report-review" v-loading="loadingQueue">
    <el-card shadow="never" class="report-review__card">
      <template #header>
        <div class="report-review__header">
          <div class="report-review__title">
            <span>{{ kindLabel }}批阅</span>
            <el-tag v-if="pendingCount" type="warning" effect="plain" size="small">
              待评 {{ pendingCount }} 条
            </el-tag>
            <el-tag v-else type="success" effect="plain" size="small">已全部评完</el-tag>
          </div>
          <div class="report-review__header-actions">
            <el-button data-test="back-manage" @click="backToManage">返回{{ kindLabel }}管理</el-button>
          </div>
        </div>
      </template>

      <el-empty
        v-if="!queue.length && !loadingQueue"
        :description="`当前没有可批阅的${kindLabel}`"
        data-test="empty-queue"
      />

      <el-row v-else :gutter="16">
        <el-col :span="9">
          <section class="report-review__panel">
            <h4>学生信息</h4>
            <template v-if="detail">
              <el-descriptions :column="1" border size="small" data-test="student-info">
                <el-descriptions-item label="姓名">
                  {{ detail.memberName ?? '未知成员' }}
                </el-descriptions-item>
                <el-descriptions-item label="学号">
                  {{ detail.memberStudentNo ?? '—' }}
                </el-descriptions-item>
                <el-descriptions-item label="方向">
                  {{ directions.nameOf(detail.directionId) }}
                </el-descriptions-item>
                <el-descriptions-item label="已入账积分">
                  {{ studentStats.points }} 分
                </el-descriptions-item>
                <el-descriptions-item :label="`${kindLabel}统计`">
                  共 {{ studentStats.total }} 条 · 已人工评 {{ studentStats.reviewed }} 条 · 平均
                  {{ studentStats.average }} 分
                </el-descriptions-item>
              </el-descriptions>
            </template>
          </section>

          <section class="report-review__panel">
            <h4>此学生{{ kindLabel }}列表</h4>
            <el-table
              :data="studentReports"
              size="small"
              highlight-current-row
              row-key="id"
              max-height="360"
              :row-class-name="({ row }) => (row.id === detail?.id ? 'is-current-row' : '')"
              data-test="student-reports"
              @row-click="onRowClick"
            >
              <el-table-column :label="reportType === 'DAILY' ? '日期' : '周开始'" width="110">
                <template #default="{ row }">
                  {{ startOf(row) }}
                </template>
              </el-table-column>
              <el-table-column label="分数" width="90">
                <template #default="{ row }">
                  <span v-if="row.finalScore !== null">{{ row.finalScore }} 分</span>
                  <el-tag v-else size="small" :type="SCORE_STATUS_META[row.scoreStatus].type" effect="plain">
                    {{ SCORE_STATUS_META[row.scoreStatus].label }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  {{ REPORT_STATUS_META[row.status].label }}
                </template>
              </el-table-column>
              <el-table-column label="更新" min-width="120">
                <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
              </el-table-column>
            </el-table>
            <div class="report-review__total" data-test="student-reports-total">
              共 {{ studentReports.length }} 条
            </div>
          </section>
        </el-col>

        <el-col :span="15">
          <section v-if="detail" class="report-review__panel" data-test="review-detail">
            <div class="report-review__detail-head">
              <h4>{{ kindLabel }}详情 · {{ periodOf(detail) }}</h4>
              <div class="report-review__detail-tags">
                <el-tag size="small" :type="REPORT_STATUS_META[detail.status].type" effect="plain">
                  {{ REPORT_STATUS_META[detail.status].label }}
                </el-tag>
                <el-tag size="small" :type="SCORE_STATUS_META[detail.scoreStatus].type" effect="plain">
                  {{ SCORE_STATUS_META[detail.scoreStatus].label }}
                </el-tag>
                <span class="report-review__progress">
                  {{ currentIndex >= 0 ? `${currentIndex + 1} / ${queue.length}` : '' }}
                </span>
              </div>
            </div>

            <div v-loading="loadingDetail" class="report-review__content">
              <ReportContentView :report="detail" :kind="reportType" />
            </div>

            <el-divider />

            <div class="report-review__score">
              <div class="report-review__score-row">
                <span class="report-review__score-label">评分</span>
                <el-radio-group v-model="score" :disabled="!canScore" data-test="score-group">
                  <el-radio-button :value="1">1 分</el-radio-button>
                  <el-radio-button :value="2">2 分</el-radio-button>
                  <el-radio-button :value="3">3 分</el-radio-button>
                </el-radio-group>
                <el-tag v-if="detail.scoreStatus === 'MANUAL'" size="small" type="primary" effect="plain">
                  已有人工评分
                </el-tag>
              </div>

              <ul class="report-review__rubric">
                <li><strong>3 分：</strong>{{ rubric.three }}</li>
                <li><strong>2 分：</strong>{{ rubric.two }}</li>
                <li><strong>1 分：</strong>{{ rubric.one }}</li>
              </ul>

              <el-alert
                v-if="isSelf"
                type="info"
                :closable="false"
                show-icon
                title="不能给自己的报告评分，可点「下一个」继续批阅他人的报告。"
              />

              <el-input
                v-model="reason"
                type="textarea"
                :rows="2"
                maxlength="1000"
                show-word-limit
                :disabled="!canScore"
                placeholder="评语（可选），会展示给学生作为评分理由"
                data-test="score-reason"
              />

              <div class="report-review__actions">
                <el-button
                  type="primary"
                  :loading="saving"
                  :disabled="!canScore || score === null"
                  data-test="save-score"
                  @click="saveScore"
                >
                  保存评分
                </el-button>
                <el-button data-test="next-report" @click="goNext">下一个</el-button>
              </div>
            </div>
          </section>

          <el-empty v-else description="从左侧选择一条报告开始批阅" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<style scoped>
.report-review__card :deep(.el-card__body) {
  padding-top: 12px;
}

.report-review__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.report-review__title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
}

.report-review__panel {
  margin-bottom: 16px;
}

.report-review__panel h4 {
  margin: 0 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.report-review__total {
  margin-top: 8px;
  text-align: right;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.report-review__detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.report-review__detail-head h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.report-review__detail-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.report-review__progress {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.report-review__content {
  margin-top: 12px;
  max-height: 46vh;
  overflow-y: auto;
  padding-right: 4px;
}

.report-review__score-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.report-review__score-label {
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.report-review__rubric {
  margin: 10px 0;
  padding-left: 18px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.7;
}

.report-review__actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}

:deep(.is-current-row) {
  background: var(--el-fill-color-light);
}
</style>
