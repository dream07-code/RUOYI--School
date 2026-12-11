<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { getQuizReviewSummary, listQuizReview, saveQuizReviewScores } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
const PAGE_SIZE = 200;
const route = useRoute();
const router = useRouter();
const assessmentId = String(route.params.assessmentId);
const title = ref("");
const questions = ref([]);
const questionId = ref("");
const filter = ref("all");
const page = ref(1);
const total = ref(0);
const rows = ref([]);
const progress = ref({ graded: 0, total: 0 });
const summary = ref(null);
const loading = ref(false);
const initialLoading = ref(true);
const saving = ref(false);
const confirming = ref(false);
const selected = computed(() => questions.value.find((item) => item.questionId === questionId.value));
const referenceAnswers = computed(() => selected.value?.referenceAnswers ?? []);
const pendingCount = computed(() => summary.value?.pendingItems ?? 0);
const canPublish = computed(() => summary.value?.canPublish ?? false);
function newKey() {
  return crypto.randomUUID();
}
async function loadSummary() {
  const data = await getQuizReviewSummary(assessmentId);
  summary.value = data;
  title.value = data.assessment?.title ?? title.value;
  questions.value = data.questions ?? [];
  if (!questions.value.some((item) => item.questionId === questionId.value)) {
    questionId.value = questions.value[0]?.questionId ?? "";
  }
}
async function loadRows() {
  if (!questionId.value) return;
  loading.value = true;
  try {
    const data = await listQuizReview(assessmentId, {
      questionId: questionId.value,
      filter: filter.value,
      page: page.value,
      size: PAGE_SIZE
    });
    rows.value = data.items.map((row) => ({
      ...row,
      // 未人工评分时留空，避免「0 分」与「未批」混为一谈；空值不会被当成改动。
      draftScore: row.manualScore,
      draftComment: row.comment ?? ""
    }));
    progress.value = data.progress;
    total.value = data.total;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function isDirty(row) {
  if (!row.answered || row.draftScore === null) return false;
  const scoreChanged = row.draftScore !== row.manualScore;
  const commentChanged = row.draftComment !== (row.comment ?? "");
  return scoreChanged || commentChanged;
}
async function save() {
  const items = rows.value.filter(isDirty).map((row) => ({
    sheetId: row.sheetId,
    position: selected.value?.position ?? 0,
    score: Number(row.draftScore),
    comment: row.draftComment,
    version: row.version ?? 1
  }));
  if (!items.length) {
    ElMessage.info("\u6CA1\u6709\u9700\u8981\u4FDD\u5B58\u7684\u6539\u52A8");
    return;
  }
  saving.value = true;
  try {
    await saveQuizReviewScores(assessmentId, { items }, newKey());
    ElMessage.success(`\u5DF2\u4FDD\u5B58 ${items.length} \u6761\u8BC4\u5206`);
    await Promise.all([loadRows(), loadSummary()]);
  } catch (error) {
    const apiError = toApiError(error);
    ElMessage.error(
      apiError.code === "VERSION_CONFLICT" ? "\u8BE5\u5206\u6570\u5DF2\u88AB\u5176\u4ED6\u8001\u5E08\u4FEE\u6539\uFF0C\u8BF7\u5237\u65B0\u540E\u91CD\u8BD5" : describeError(apiError)
    );
  } finally {
    saving.value = false;
  }
}
async function confirmAutoScored() {
  if (!selected.value) return;
  confirming.value = true;
  try {
    const target = [];
    let current = 1;
    while (true) {
      const data = await listQuizReview(assessmentId, {
        questionId: questionId.value,
        filter: "all",
        page: current,
        size: 200
      });
      for (const row of data.items) {
        if (row.answered && row.manualScore === null && row.autoAwarded > 0 && row.version !== null) {
          target.push({
            sheetId: row.sheetId,
            position: selected.value.position,
            score: row.autoAwarded,
            comment: "",
            version: row.version
          });
        }
      }
      if (current * 200 >= data.total) break;
      current += 1;
    }
    if (!target.length) {
      ElMessage.info("\u6CA1\u6709\u53EF\u786E\u8BA4\u7684\u81EA\u52A8\u5224\u5206");
      return;
    }
    for (let index = 0; index < target.length; index += 200) {
      await saveQuizReviewScores(
        assessmentId,
        { items: target.slice(index, index + 200) },
        newKey()
      );
    }
    ElMessage.success(`\u5DF2\u786E\u8BA4 ${target.length} \u6761\u81EA\u52A8\u5224\u5206`);
    await Promise.all([loadRows(), loadSummary()]);
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    confirming.value = false;
  }
}
function onPageChange() {
  void loadRows();
}
function goResults() {
  void router.push({ name: "oj-assessment-results", params: { assessmentId } });
}
watch(questionId, () => {
  if (initialLoading.value) return;
  page.value = 1;
  void loadRows();
});
watch(filter, () => {
  page.value = 1;
  void loadRows();
});
onMounted(async () => {
  try {
    await loadSummary();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    initialLoading.value = false;
  }
  if (questionId.value) await loadRows();
});
</script>

<template>
  <div class="review-page">
    <div class="review-header">
      <div>
        <h2 class="review-title">填空阅卷</h2>
        <p class="review-subtitle">{{ title }}</p>
      </div>
      <div class="review-actions">
        <el-button :disabled="!canPublish" data-test="go-results" @click="goResults">
          去发布成绩{{ canPublish ? '' : `（全场还有 ${pendingCount} 条未批）` }}
        </el-button>
        <el-button type="primary" :loading="saving" data-test="save" @click="save">保存评分</el-button>
      </div>
    </div>

    <el-skeleton v-if="initialLoading" :rows="8" animated />

    <el-alert
      v-else-if="!questions.length"
      type="info"
      :closable="false"
      title="本场考核没有填空题，无需人工阅卷。"
    />

    <template v-else>
      <div class="review-toolbar">
        <el-select v-model="questionId" class="review-question" placeholder="选择题目">
          <el-option
            v-for="item in questions"
            :key="item.questionId"
            :label="`第 ${item.position} 题 · ${item.score} 分 · ${item.stem.slice(0, 24)}`"
            :value="item.questionId"
          />
        </el-select>
        <el-radio-group v-model="filter" data-test="filter">
          <el-radio-button value="all">全部</el-radio-button>
          <el-radio-button value="pending">未批</el-radio-button>
          <el-radio-button value="auto_zero">自动 0 分</el-radio-button>
          <el-radio-button value="manual">已调整</el-radio-button>
        </el-radio-group>
        <span class="review-progress">
          本题已批 {{ progress.graded }} / {{ progress.total }} 人
          <template v-if="pendingCount > 0"> · 全场待批 {{ pendingCount }} 条</template>
          <template v-else> · 全场已批完</template>
          <template v-if="total"> · 当前列表 {{ total }} 条</template>
        </span>
        <el-button :loading="confirming" data-test="confirm-auto" @click="confirmAutoScored">
          全部确认自动分
        </el-button>
      </div>

      <section v-if="selected" class="review-stem-card">
        <header class="review-stem-head">
          <span class="review-stem-no">第 {{ selected.position }} 题</span>
          <el-tag size="small" effect="plain">填空</el-tag>
          <span class="review-stem-score">{{ selected.score }} 分</span>
          <span class="review-stem-hint">题干与参考答案仅阅卷人可见</span>
        </header>
        <pre class="review-stem-text">{{ selected.stem }}</pre>
        <div v-if="referenceAnswers.length" class="review-reference">
          <span class="review-reference-label">评分参考</span>
          <ol class="review-reference-list">
            <li v-for="(answer, index) in referenceAnswers" :key="index">{{ answer }}</li>
          </ol>
        </div>
        <p v-if="selected.analysis" class="review-analysis">解析：{{ selected.analysis }}</p>
      </section>

      <el-table v-loading="loading" :data="rows" row-key="sheetId" stripe>
        <el-table-column type="expand">
          <template #default="{ row }">
            <pre v-if="row.answered" class="review-code">{{ row.answer }}</pre>
            <span v-else class="review-empty">未作答</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="memberName" label="学生" width="120" />
        <el-table-column label="作答" min-width="240">
          <template #default="{ row }">
            <span v-if="!row.answered" class="review-empty">未作答</span>
            <span v-else class="review-preview">{{ (String(row.answer ?? '').split('\n')[0] ?? '').slice(0, 60) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="自动分" width="90">
          <template #default="{ row }">{{ row.answered ? row.autoAwarded : '—' }}</template>
        </el-table-column>
        <el-table-column label="得分" width="150">
          <template #default="{ row }">
            <el-input-number
              v-model="row.draftScore"
              :min="0"
              :max="selected?.score ?? 100"
              :disabled="!row.answered"
              :data-test="`score-${row.sheetId}`"
              controls-position="right"
            />
          </template>
        </el-table-column>
        <el-table-column label="评语" min-width="200">
          <template #default="{ row }">
            <el-input
              v-model="row.draftComment"
              maxlength="500"
              :disabled="!row.answered"
              :data-test="`comment-${row.sheetId}`"
              placeholder="可选"
            />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="!row.answered" type="info" effect="plain">未作答</el-tag>
            <el-tag v-else-if="row.reviewed" type="success" effect="plain">已复核</el-tag>
            <el-tag v-else type="warning" effect="plain">待批</el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > PAGE_SIZE"
        :current-page="page"
        class="review-pagination"
        :page-size="PAGE_SIZE"
        :total="total"
        layout="prev, pager, next"
        @current-change="onPageChange"
      />
    </template>
  </div>
</template>

<style scoped>
.review-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.review-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.review-title {
  margin: 0;
  font-size: 20px;
}
.review-subtitle {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
}
.review-actions {
  display: flex;
  gap: 8px;
}
.review-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}
.review-question {
  width: 360px;
}
.review-progress {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
.review-stem-card {
  padding: 12px 16px;
  background: var(--el-fill-color-lighter);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}
.review-stem-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.review-stem-no {
  font-weight: 600;
}
.review-stem-score {
  color: var(--el-text-color-regular);
  font-size: 13px;
}
.review-stem-hint {
  margin-left: auto;
  color: var(--el-text-color-placeholder);
  font-size: 12px;
}
.review-stem-text {
  margin: 0;
  max-height: 40vh;
  overflow: auto;
  color: var(--el-text-color-primary);
  font-family: inherit;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.review-reference {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--el-border-color);
  font-size: 13px;
}
.review-reference-label {
  flex: none;
  color: var(--el-text-color-secondary);
}
.review-reference-list {
  margin: 0;
  padding-left: 18px;
  color: var(--el-text-color-regular);
  word-break: break-word;
}
.review-analysis {
  margin: 8px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  white-space: pre-wrap;
}
.review-code {
  margin: 0;
  padding: 12px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 13px;
  white-space: pre-wrap;
}
.review-preview {
  color: var(--el-text-color-regular);
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 12px;
}
.review-empty {
  color: var(--el-text-color-placeholder);
}
.review-pagination {
  justify-content: flex-end;
}
</style>
