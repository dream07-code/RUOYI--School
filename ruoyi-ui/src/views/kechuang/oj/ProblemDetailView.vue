<script setup>
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  getAssessmentProblem,
  getPracticeTestCases,
  listAssessments,
  retireAssessmentProblem
} from "@/api/kechuang/modules/oj";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { difficultyMetaLabel, languageLabel, problemStatusMeta } from "@/components/kechuang/ojMeta";
import { Edit, Promotion } from "@element-plus/icons-vue";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const problemId = computed(() => route.params.problemId);
const problem = ref(null);
const loading = ref(false);
const actionLoading = ref(false);
const practiceLoading = ref(false);
const practiceVisible = ref(false);
const practiceTestCases = ref([]);
const canManage = computed(() => auth.isAdmin || auth.isLeader);
async function load() {
  loading.value = true;
  try {
    problem.value = await getAssessmentProblem(problemId.value);
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function showPracticeTestCases() {
  practiceLoading.value = true;
  try {
    const response = await getPracticeTestCases(problemId.value);
    practiceTestCases.value = response.practiceTestCases;
    practiceVisible.value = true;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    practiceLoading.value = false;
  }
}
function startPractice() {
  void router.push({ name: "oj-practice-code", params: { problemId: problemId.value } });
}
async function startSolve() {
  actionLoading.value = true;
  try {
    const assessments = await listAssessments();
    const target = assessments.items.find(
      (assessment) => assessment.status === "PUBLISHED" && assessment.problemIds.includes(problemId.value) && (auth.isAdmin || auth.isLeader || assessment.directionId === auth.user?.directionId)
    );
    if (!target) {
      ElMessage.warning("\u5F53\u524D\u6CA1\u6709\u5305\u542B\u8BE5\u9898\u7684\u53EF\u63D0\u4EA4\u8003\u6838");
      return;
    }
    void router.push({
      name: "oj-submit-code",
      params: { assessmentId: target.id, problemId: problemId.value }
    });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    actionLoading.value = false;
  }
}
async function retire() {
  if (!problem.value) return;
  const confirmed = await ElMessageBox.confirm(
    "\u9000\u5F79\u540E\u9898\u76EE\u4E0D\u518D\u7528\u4E8E\u65B0\u8003\u6838\uFF1B\u5DF2\u7ECF\u53D1\u5E03\u8003\u6838\u4E2D\u7684\u9898\u76EE\u4E0D\u4F1A\u88AB\u7269\u7406\u5220\u9664\u3002",
    "\u786E\u8BA4\u9000\u5F79\u9898\u76EE\uFF1F",
    { type: "warning", confirmButtonText: "\u786E\u8BA4\u9000\u5F79", cancelButtonText: "\u53D6\u6D88" }
  ).then(() => true).catch(() => false);
  if (!confirmed) return;
  actionLoading.value = true;
  try {
    problem.value = await retireAssessmentProblem(
      problem.value.id,
      { version: problem.value.version },
      newIdempotencyKey()
    );
    ElMessage.success("\u9898\u76EE\u5DF2\u9000\u5F79");
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u9898\u76EE\u7248\u672C\u5DF2\u53D8\u5316\uFF0C\u5DF2\u5237\u65B0");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    actionLoading.value = false;
  }
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <div class="page__header">
        <div>
          <span class="problem-title">{{ problem?.title ?? '题目详情' }}</span>
          <el-tag
            v-if="problem"
            class="status-tag"
            :type="problemStatusMeta(problem.status).type"
            effect="plain"
          >
            {{ problemStatusMeta(problem.status).label }}
          </el-tag>
          <el-tag
            v-if="problem?.source === 'AI'"
            class="status-tag"
            type="success"
            effect="plain"
          >
            AI 生成
          </el-tag>
        </div>
        <div v-if="problem" class="header-actions">
          <el-button
            v-if="auth.isStudent && problem.status === 'PUBLISHED'"
            data-test="show-practice-test-cases"
            :loading="practiceLoading"
            @click="showPracticeTestCases"
          >
            查看练习测试点
          </el-button>
          <el-button
            v-if="auth.isStudent && problem.status === 'PUBLISHED'"
            data-test="practice-solve"
            type="success"
            plain
            @click="startPractice"
          >
            练习做题
          </el-button>
          <el-button
            v-if="auth.isStudent && problem.status === 'PUBLISHED'"
            type="success"
            :icon="Promotion"
            :loading="actionLoading"
            @click="startSolve"
          >
            开始提交
          </el-button>
          <el-button
            v-if="canManage"
            :icon="Edit"
            @click="router.push({ name: 'oj-problem-edit', params: { problemId: problem.id } })"
          >
            编辑
          </el-button>
          <el-button
            v-if="canManage && problem.status !== 'RETIRED'"
            type="danger"
            plain
            :loading="actionLoading"
            @click="retire"
          >
            退役
          </el-button>
        </div>
      </div>
    </template>

    <template v-if="problem">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="难度">
          <el-tag :type="difficultyMetaLabel(problem.difficulty).type" effect="plain">
            {{ difficultyMetaLabel(problem.difficulty).label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="时间限制">{{ problem.timeLimitMs }} ms</el-descriptions-item>
        <el-descriptions-item label="内存限制">{{ Math.round(problem.memoryLimitKb / 1024) }} MB</el-descriptions-item>
        <el-descriptions-item label="允许语言" :span="2">
          {{ problem.allowedLanguages.map(languageLabel).join('、') }}
        </el-descriptions-item>
        <el-descriptions-item label="标签">{{ problem.tags.join('、') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="摘要" :span="3">{{ problem.summary }}</el-descriptions-item>
      </el-descriptions>

      <el-divider content-position="left">题面</el-divider>
      <div class="problem-text">{{ problem.description }}</div>

      <el-row :gutter="16" class="format-row">
        <el-col :span="12">
          <section class="format-panel">
            <h3>输入格式</h3>
            <div class="problem-text">{{ problem.inputFormat }}</div>
          </section>
        </el-col>
        <el-col :span="12">
          <section class="format-panel">
            <h3>输出格式</h3>
            <div class="problem-text">{{ problem.outputFormat }}</div>
          </section>
        </el-col>
      </el-row>

      <el-divider content-position="left">示例</el-divider>
      <article v-for="(item, index) in problem.examples" :key="index" class="example-card">
        <h3>示例 {{ index + 1 }}{{ item.explanation ? ` · ${item.explanation}` : '' }}</h3>
        <el-row :gutter="16">
          <el-col :span="12">
            <div class="code-label">输入</div>
            <pre class="code-block">{{ item.input }}</pre>
          </el-col>
          <el-col :span="12">
            <div class="code-label">输出</div>
            <pre class="code-block">{{ item.output }}</pre>
          </el-col>
        </el-row>
      </article>
    </template>

    <el-dialog v-model="practiceVisible" title="题库练习测试点" width="680px">
      <el-alert
        type="success"
        :closable="false"
        show-icon
        title="仅用于题库练习"
        description="这些测试点不会用于正式考核判题，也不会向正式考核结果泄露。"
      />
      <el-table :data="practiceTestCases" max-height="360" class="practice-table">
        <el-table-column prop="position" label="#" width="60" />
        <el-table-column label="输入" min-width="220">
          <template #default="{ row }"><pre class="practice-code">{{ row.input }}</pre></template>
        </el-table-column>
        <el-table-column label="期望输出" min-width="180">
          <template #default="{ row }"><pre class="practice-code">{{ row.expectedOutput }}</pre></template>
        </el-table-column>
      </el-table>
      <el-empty v-if="practiceTestCases.length === 0" description="本题暂未配置练习测试点" />
      <template #footer>
        <el-button @click="practiceVisible = false">关闭</el-button>
        <el-button type="success" data-test="dialog-practice-solve" @click="practiceVisible = false; startPractice()">
          去练习
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.practice-table {
  margin-top: 12px;
}

.practice-code {
  margin: 0;
  overflow: auto;
  white-space: pre-wrap;
  font-family: var(--el-font-family-mono, ui-monospace, SFMono-Regular, Consolas, monospace);
}
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.problem-title {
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

.problem-text {
  color: var(--el-text-color-primary);
  line-height: 1.8;
  white-space: pre-wrap;
}

.format-row {
  margin-top: 16px;
}

.format-panel,
.example-card {
  height: 100%;
  padding: 17px;
  border: 1px solid var(--app-border);
  border-radius: 7px;
  background: var(--app-surface-soft);
}

.format-panel h3,
.example-card h3 {
  margin: 0 0 13px;
  color: var(--app-ink);
  font-size: 13px;
}

.example-card {
  margin-bottom: 12px;
}

.code-label {
  margin-bottom: 6px;
  color: var(--el-text-color-secondary);
}

.code-block {
  min-height: 72px;
  margin: 0;
  padding: 12px;
  overflow: auto;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background: var(--el-fill-color-light);
  white-space: pre-wrap;
}
</style>
