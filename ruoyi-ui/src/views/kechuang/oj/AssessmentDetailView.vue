<script setup>
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  closeAssessment,
  getAssessment,
  listAssessmentProblems,
  publishAssessment
} from "@/api/kechuang/modules/oj";
import { listQuizQuestions } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { assessmentStatusMeta, difficultyMetaLabel, languageLabel, problemStatusMeta } from "@/components/kechuang/ojMeta";
import { DataAnalysis, Edit, Lock, Promotion } from "@element-plus/icons-vue";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const assessmentId = computed(() => route.params.assessmentId);
const assessment = ref(null);
const problems = ref([]);
const quizzes = ref([]);
const loading = ref(false);
const actionLoading = ref(false);
const canManage = computed(() => auth.isAdmin || auth.isLeader);
const structureItems = computed(() => {
  const current = assessment.value;
  if (!current) return [];
  const raw = current.items ?? current.problemIds.map((refId, index) => ({
    position: index + 1,
    type: "PROGRAM",
    refId,
    score: 100
  }));
  return raw.map((item) => ({
    ...item,
    title: item.type === "PROGRAM" ? problems.value.find((p) => p.id === item.refId)?.title ?? item.refId : quizzes.value.find((q) => q.id === item.refId)?.stem ?? item.refId,
    quizType: item.type === "QUIZ" ? quizzes.value.find((q) => q.id === item.refId)?.type : void 0
  }));
});
async function load() {
  loading.value = true;
  try {
    const current = await getAssessment(assessmentId.value);
    assessment.value = current;
    const items = current.items ?? current.problemIds.map((refId, index) => ({
      position: index + 1,
      type: "PROGRAM",
      refId,
      score: 100
    }));
    const programIds = [...new Set(items.filter((item) => item.type === "PROGRAM").map((item) => item.refId))];
    const quizIds = [...new Set(items.filter((item) => item.type === "QUIZ").map((item) => item.refId))];
    const requests = [
      listAssessmentProblems({ ids: programIds.join(","), size: Math.max(programIds.length, 1) })
    ];
    if (auth.isAdmin || auth.isLeader) {
      requests.push(listQuizQuestions({ ids: quizIds.join(","), size: Math.max(quizIds.length, 1) }));
    }
    const [problemPage, quizPage] = await Promise.all(requests);
    problems.value = problemPage.items.filter((problem) => programIds.includes(problem.id));
    if (quizPage) quizzes.value = quizPage.items;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function runCommand(command) {
  const current = assessment.value;
  if (!current) return;
  const confirmed = await ElMessageBox.confirm(
    command === "publish" ? "\u53D1\u5E03\u540E\u5B66\u751F\u53EF\u4EE5\u5F00\u59CB\u63D0\u4EA4\uFF0C\u9898\u76EE\u96C6\u5408\u4E0D\u53EF\u518D\u5220\u9664\u3002" : "\u5173\u95ED\u540E\u4E0D\u518D\u63A5\u6536\u65B0\u63D0\u4EA4\uFF0C\u5DF2\u6709\u7ED3\u679C\u4ECD\u53EF\u67E5\u770B\u548C\u6279\u9605\u3002",
    command === "publish" ? "\u786E\u8BA4\u53D1\u5E03\u8003\u6838\uFF1F" : "\u786E\u8BA4\u5173\u95ED\u8003\u6838\uFF1F",
    { type: "warning", confirmButtonText: "\u786E\u8BA4", cancelButtonText: "\u53D6\u6D88" }
  ).then(() => true).catch(() => false);
  if (!confirmed) return;
  actionLoading.value = true;
  try {
    const payload = { version: current.version };
    assessment.value = command === "publish" ? await publishAssessment(current.id, payload, newIdempotencyKey()) : await closeAssessment(current.id, payload, newIdempotencyKey());
    ElMessage.success(command === "publish" ? "\u8003\u6838\u5DF2\u53D1\u5E03" : "\u8003\u6838\u5DF2\u5173\u95ED");
    await load();
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u8003\u6838\u72B6\u6001\u5DF2\u88AB\u4ED6\u4EBA\u66F4\u65B0\uFF0C\u5DF2\u5237\u65B0");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    actionLoading.value = false;
  }
}
function goProblem(problem) {
  void router.push({ name: "oj-problem-detail", params: { problemId: problem.id } });
}
function goSolve(problem) {
  void router.push({
    name: "oj-submit-code",
    params: { assessmentId: assessmentId.value, problemId: problem.id }
  });
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <div class="page__header">
        <div>
          <span class="assessment-title">{{ assessment?.title ?? '考核详情' }}</span>
          <el-tag
            v-if="assessment"
            class="status-tag"
            :type="assessmentStatusMeta(assessment.status).type"
            effect="plain"
          >
            {{ assessmentStatusMeta(assessment.status).label }}
          </el-tag>
          <el-tag v-if="assessment?.pointsEnabled" type="warning" effect="plain">积分考核</el-tag>
        </div>
        <div v-if="assessment" class="header-actions">
          <el-button
            v-if="canManage && assessment.status === 'DRAFT'"
            :icon="Edit"
            @click="router.push({ name: 'oj-assessment-edit', params: { assessmentId: assessment.id } })"
          >
            编辑
          </el-button>
          <el-button
            v-if="canManage && assessment.status === 'DRAFT'"
            type="primary"
            :icon="Promotion"
            :loading="actionLoading"
            @click="runCommand('publish')"
          >
            发布
          </el-button>
          <el-button
            v-if="canManage && assessment.status === 'PUBLISHED'"
            type="warning"
            :icon="Lock"
            :loading="actionLoading"
            @click="runCommand('close')"
          >
            关闭
          </el-button>
          <el-button :icon="DataAnalysis" @click="router.push({ name: 'oj-assessment-results', params: { assessmentId } })">
            查看结果
          </el-button>
          <el-button
            v-if="canManage && (assessment.status === 'CLOSED' || assessment.status === 'ARCHIVED')"
            @click="router.push({ name: 'oj-assessment-quiz-review', params: { assessmentId } })"
          >
            填空阅卷
          </el-button>
          <el-button
            v-if="assessment.status === 'PUBLISHED' && auth.isStudent && (assessment.items?.length ?? assessment.problemIds.length) > 0"
            type="success"
            @click="router.push({ name: 'oj-assessment-paper', params: { assessmentId } })"
          >
            进入考试
          </el-button>
        </div>
      </div>
    </template>

    <el-descriptions v-if="assessment" :column="2" border>
      <el-descriptions-item label="方向">{{ assessment.directionName }}</el-descriptions-item>
      <el-descriptions-item label="允许语言">
        {{ assessment.allowedLanguages.map(languageLabel).join('、') }}
      </el-descriptions-item>
      <el-descriptions-item label="开始时间">{{ assessment.startAt }}</el-descriptions-item>
      <el-descriptions-item label="截止时间">{{ assessment.endAt }}</el-descriptions-item>
      <el-descriptions-item label="说明" :span="2">{{ assessment.description }}</el-descriptions-item>
    </el-descriptions>

    <el-divider content-position="left">题目列表</el-divider>

    <el-table :data="problems" row-key="id">      <el-table-column prop="title" label="题目" min-width="220" show-overflow-tooltip />
      <el-table-column prop="summary" label="摘要" min-width="240" show-overflow-tooltip />
      <el-table-column label="难度" width="90">
        <template #default="{ row }">
          <el-tag :type="difficultyMetaLabel(row.difficulty).type" effect="plain">
            {{ difficultyMetaLabel(row.difficulty).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="problemStatusMeta(row.status).type" effect="plain">
            {{ problemStatusMeta(row.status).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="限制" width="150">
        <template #default="{ row }">{{ row.timeLimitMs }} ms / {{ Math.round(row.memoryLimitKb / 1024) }} MB</template>
      </el-table-column>
      <el-table-column label="操作" width="170">
        <template #default="{ row }">
          <el-button link type="primary" @click="goProblem(row)">查看</el-button>
          <el-button
            v-if="assessment?.status === 'PUBLISHED' && auth.isStudent"
            link
            type="success"
            @click="goSolve(row)"
          >
            做题
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <template v-if="canManage && structureItems.length">
      <el-divider content-position="left">条目结构（混合试卷）</el-divider>
      <el-table :data="structureItems" row-key="position">
        <el-table-column prop="position" label="题号" width="70" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag
              :type="row.type === 'PROGRAM' ? 'primary' : 'warning'"
              effect="plain"
            >
              {{ row.type === 'PROGRAM' ? '程序设计' : QUIZ_TYPE_META[row.quizType ?? 'FILL_BLANK'].label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="题目" min-width="280" show-overflow-tooltip>
          <template #default="{ row }">{{ row.title }}</template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="90" />
      </el-table>
    </template>
  </el-card>
</template>

<style scoped>
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.assessment-title {
  font-size: 18px;
  font-weight: 600;
}

.status-tag {
  margin-left: 10px;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
