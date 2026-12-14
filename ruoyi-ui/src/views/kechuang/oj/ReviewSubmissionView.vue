<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import {
  createAssessmentReview,
  getAssessmentProblem,
  getAssessmentSubmission,
  getSubmissionCode,
  listAssessmentReviews
} from "@/api/kechuang/modules/oj";
import { reviewReturnAction } from "@/utils/kechuang/backNavigation";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { memberNameLabel, scoreLabel, submissionStatusMeta, verdictMeta } from "@/components/kechuang/ojMeta";
import CodeEditor from "@/components/kechuang/CodeEditor.vue";
const route = useRoute();
const router = useRouter();
const submissionId = computed(() => route.params.submissionId);
const redirect = computed(() => typeof route.query.redirect === "string" ? route.query.redirect : "");
const submission = ref(null);
const problem = ref(null);
const reviews = ref([]);
const submittedCode = ref("");
const loading = ref(false);
const saving = ref(false);
const formRef = ref();
const form = reactive({
  score: 80,
  comment: ""
});
const rules = {
  score: [{ required: true, type: "number", min: 0, max: 100, message: "\u8BC4\u5206\u5FC5\u987B\u662F 0 \u5230 100", trigger: "change" }],
  comment: [{ required: true, min: 1, max: 2e3, message: "\u8BF7\u8F93\u5165\u6279\u9605\u610F\u89C1", trigger: "blur" }]
};
const activeReview = computed(() => reviews.value.find((review) => review.status === "ACTIVE") ?? null);
const autoScore = computed(() => {
  const judge = submission.value?.judgeResult;
  if (!judge || judge.verdict === "INTERNAL_ERROR" || judge.totalTestCases <= 0) return null;
  return Math.round(judge.passedTestCases * 100 / judge.totalTestCases);
});
const nextReviewVersion = computed(() => (activeReview.value?.version ?? 0) + 1);
async function load() {
  loading.value = true;
  try {
    submission.value = await getAssessmentSubmission(submissionId.value);
    try {
      submittedCode.value = (await getSubmissionCode(submissionId.value)).code;
    } catch {
      submittedCode.value = "";
    }
    const [currentProblem, reviewPage] = await Promise.all([
      getAssessmentProblem(submission.value.problemId),
      listAssessmentReviews(submissionId.value)
    ]);
    problem.value = currentProblem;
    reviews.value = reviewPage.items;
    if (reviewPage.items.some((item) => item.status === "ACTIVE")) {
      form.score = activeReview.value?.score ?? form.score;
    } else if (autoScore.value !== null) {
      form.score = autoScore.value;
    }
    if (activeReview.value?.comment) form.comment = activeReview.value.comment;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid || !submission.value) return;
  saving.value = true;
  try {
    await createAssessmentReview(
      submission.value.id,
      {
        submissionVersion: submission.value.version,
        reviewVersion: nextReviewVersion.value,
        score: form.score,
        comment: form.comment.trim()
      },
      newIdempotencyKey()
    );
    ElMessage.success("\u4EBA\u5DE5\u8BC4\u5206\u5DF2\u786E\u8BA4\uFF0C\u5DF2\u8986\u76D6\u81EA\u52A8\u5206");
    const back = typeof window.history.state?.back === "string" ? window.history.state.back : null;
    if (redirect.value.startsWith("/oj/")) {
      if (reviewReturnAction(redirect.value, back) === "history") {
        void router.back();
      } else {
        void router.replace(redirect.value);
      }
    } else {
      const detailPath = `/oj/submissions/${submission.value.id}`;
      if (reviewReturnAction(detailPath, back) === "history") {
        void router.back();
      } else {
        void router.replace({ name: "oj-submission-detail", params: { submissionId: submission.value.id } });
      }
    }
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u63D0\u4EA4\u6216\u6279\u9605\u7248\u672C\u5DF2\u53D8\u5316\uFF0C\u5DF2\u5237\u65B0\uFF0C\u8BF7\u91CD\u65B0\u786E\u8BA4");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    saving.value = false;
  }
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>人工批阅 · {{ submission?.id ?? '' }}</template>

    <el-alert type="warning" :closable="false" show-icon class="review-notice">
      自动分按通过的测试点比例计算；这里确认的人工分会覆盖自动分，OJ 技术判定保持独立。
    </el-alert>

    <template v-if="submission">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="题目">{{ problem?.title ?? submission.problemId }}</el-descriptions-item>
        <el-descriptions-item label="成员">{{ memberNameLabel(submission) }}</el-descriptions-item>
        <el-descriptions-item label="提交状态">
          <el-tag :type="submissionStatusMeta(submission.status).type" effect="plain">
            {{ submissionStatusMeta(submission.status).label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="提交版本">v{{ submission.version }}</el-descriptions-item>
        <el-descriptions-item label="OJ 判定">
          <el-tag v-if="submission.judgeResult" :type="verdictMeta(submission.judgeResult.verdict).type" effect="plain">
            {{ verdictMeta(submission.judgeResult.verdict).label }}
          </el-tag>
          <span v-else>—</span>
        </el-descriptions-item>
        <el-descriptions-item label="自动分（按测试点）">{{ scoreLabel(autoScore) }}</el-descriptions-item>
        <el-descriptions-item v-if="activeReview" label="当前人工评分" :span="2">
          {{ activeReview.score }} 分 · {{ activeReview.comment }}
        </el-descriptions-item>
      </el-descriptions>

      <template v-if="submittedCode">
        <el-divider content-position="left">提交代码</el-divider>
        <CodeEditor
          :model-value="submittedCode"
          :language="submission.language"
          readonly
          height="360px"
        />
      </template>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        class="review-form"
        @submit.prevent
      >
        <el-form-item label="人工评分（0–100）" prop="score">
          <el-slider v-model="form.score" :min="0" :max="100" show-input />
        </el-form-item>
        <el-form-item label="批阅意见" prop="comment">
          <el-input
            v-model="form.comment"
            type="textarea"
            :rows="6"
            maxlength="2000"
            show-word-limit
            placeholder="说明评分依据、改进建议或待复核事项"
          />
        </el-form-item>
        <div class="form-actions">
          <el-button type="primary" :loading="saving" @click="save">
            {{ activeReview ? `确认新版本 v${nextReviewVersion}` : '确认人工评分' }}
          </el-button>
          <el-button @click="router.back()">取消</el-button>
        </div>
      </el-form>
    </template>
  </el-card>
</template>

<style scoped>
.review-notice {
  margin-bottom: 16px;
}

.review-form {
  max-width: 760px;
  margin-top: 20px;
}

.form-actions {
  display: flex;
  gap: 12px;
}
</style>
