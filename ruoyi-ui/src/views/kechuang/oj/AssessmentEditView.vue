<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import {
  createAssessment,
  getAssessment,
  listAssessmentProblems,
  updateAssessment
} from "@/api/kechuang/modules/oj";
import { listQuizQuestions } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { languageLabel } from "@/components/kechuang/ojMeta";
import { QUIZ_TYPE_META } from "@/components/kechuang/quizMeta";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const directions = useDirectionsStore();
const assessmentId = computed(
  () => typeof route.params.assessmentId === "string" ? route.params.assessmentId : null
);
const isNew = computed(() => assessmentId.value === null);
const assessment = ref(null);
const problems = ref([]);
const quizzes = ref([]);
const loading = ref(false);
const saving = ref(false);
const formRef = ref();
const form = reactive({
  title: "",
  description: "",
  directionId: "",
  startAt: "",
  endAt: "",
  allowedLanguages: ["java", "python"],
  pointsEnabled: false
});
const items = ref([]);
const selectedProgram = ref("");
const selectedQuiz = ref("");
const DEFAULT_SCORE = { PROGRAM: 100, QUIZ: 5 };
const rules = {
  title: [{ required: true, message: "\u8BF7\u8F93\u5165\u8003\u6838\u6807\u9898", trigger: "blur" }],
  description: [{ required: true, message: "\u8BF7\u8F93\u5165\u8003\u6838\u8BF4\u660E", trigger: "blur" }],
  directionId: [{ required: true, message: "\u8BF7\u9009\u62E9\u65B9\u5411", trigger: "change" }],
  startAt: [{ required: true, message: "\u8BF7\u9009\u62E9\u5F00\u59CB\u65F6\u95F4", trigger: "change" }],
  endAt: [{ required: true, message: "\u8BF7\u9009\u62E9\u622A\u6B62\u65F6\u95F4", trigger: "change" }],
  allowedLanguages: [{ required: true, type: "array", message: "\u8BF7\u9009\u62E9\u5141\u8BB8\u8BED\u8A00", trigger: "change" }]
};
const languageOptions = ["java", "python", "cpp", "javascript", "go", "rust"].map(
  (value) => ({ value, label: languageLabel(value) })
);
const totalScore = computed(() => items.value.reduce((sum, item) => sum + item.score, 0));
function programLabel(problem) {
  return `${problem.title}\uFF08${problem.difficulty}\uFF09`;
}
function quizLabel(question) {
  return `${QUIZ_TYPE_META[question.type].label} \xB7 ${question.stem.slice(0, 30)}`;
}
function addItem(type) {
  const refId = type === "PROGRAM" ? selectedProgram.value : selectedQuiz.value;
  if (!refId) {
    ElMessage.warning(type === "PROGRAM" ? "\u8BF7\u5148\u9009\u62E9\u7A0B\u5E8F\u9898" : "\u8BF7\u5148\u9009\u62E9\u5BA2\u89C2\u9898");
    return;
  }
  if (items.value.some((item) => item.type === type && item.refId === refId)) {
    ElMessage.warning("\u8BE5\u9898\u5DF2\u5728\u8BD5\u5377\u4E2D\uFF0C\u4E00\u573A\u8003\u6838\u540C\u4E00\u9898\u53EA\u80FD\u6302\u4E00\u6B21");
    return;
  }
  const problem = problems.value.find((p) => p.id === refId);
  const question = quizzes.value.find((q) => q.id === refId);
  const label = type === "PROGRAM" ? programLabel(problem ?? { title: refId, difficulty: "EASY" }) : quizLabel(question ?? { type: "FILL_BLANK", stem: refId });
  items.value.push({ type, refId, score: DEFAULT_SCORE[type], label });
  if (type === "PROGRAM") selectedProgram.value = "";
  else selectedQuiz.value = "";
}
function move(index, delta) {
  const target = index + delta;
  if (target < 0 || target >= items.value.length) return;
  const list = items.value;
  [list[index], list[target]] = [list[target], list[index]];
}
function remove(index) {
  items.value.splice(index, 1);
}
async function load() {
  loading.value = true;
  try {
    await directions.ensureLoaded();
    const [problemPage, quizPage] = await Promise.all([
      listAssessmentProblems(),
      listQuizQuestions({ page: 1, size: 100 })
    ]);
    problems.value = problemPage.items.filter((problem) => problem.status !== "RETIRED");
    quizzes.value = quizPage.items.filter((q) => q.status !== "RETIRED");
    if (assessmentId.value) {
      assessment.value = await getAssessment(assessmentId.value);
      form.title = assessment.value.title;
      form.description = assessment.value.description;
      form.directionId = assessment.value.directionId;
      form.startAt = assessment.value.startAt;
      form.endAt = assessment.value.endAt;
      form.pointsEnabled = assessment.value.pointsEnabled ?? false;
      form.allowedLanguages = [...assessment.value.allowedLanguages];
      const raw = assessment.value.items ?? assessment.value.problemIds.map((refId, index) => ({
        position: index + 1,
        type: "PROGRAM",
        refId,
        score: 100
      }));
      items.value = raw.map((item) => {
        const problem = problems.value.find((p) => p.id === item.refId);
        const question = quizzes.value.find((q) => q.id === item.refId);
        return {
          type: item.type,
          refId: item.refId,
          score: item.score,
          label: item.type === "PROGRAM" ? programLabel(problem ?? { title: item.refId, difficulty: "EASY" }) : quizLabel(question ?? { type: "FILL_BLANK", stem: item.refId })
        };
      });
    } else {
      form.directionId = auth.user?.directionId ?? directions.items[0]?.id ?? "";
    }
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  if (items.value.length === 0) {
    ElMessage.warning("\u8BF7\u81F3\u5C11\u6302\u4E00\u9053\u9898\u76EE");
    return;
  }
  saving.value = true;
  try {
    const base = {
      title: form.title.trim(),
      description: form.description.trim(),
      startAt: form.startAt,
      endAt: form.endAt,
      allowedLanguages: form.allowedLanguages,
      pointsEnabled: form.pointsEnabled,
      items: items.value.map(({ type, refId, score }, index) => ({
        position: index + 1,
        type,
        refId,
        score
      }))
    };
    if (isNew.value) {
      const created = await createAssessment(
        { ...base, directionId: form.directionId },
        newIdempotencyKey()
      );
      ElMessage.success("\u8003\u6838\u8349\u7A3F\u5DF2\u521B\u5EFA");
      void router.replace({ name: "oj-assessment-detail", params: { assessmentId: created.id } });
      return;
    }
    const payload = { version: assessment.value.version, ...base };
    const updated = await updateAssessment(assessment.value.id, payload);
    ElMessage.success("\u8003\u6838\u8349\u7A3F\u5DF2\u4FDD\u5B58");
    void router.replace({ name: "oj-assessment-detail", params: { assessmentId: updated.id } });
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u8003\u6838\u5DF2\u88AB\u4ED6\u4EBA\u66F4\u65B0\uFF0C\u5DF2\u5237\u65B0\u8868\u5355\uFF0C\u8BF7\u786E\u8BA4\u540E\u518D\u4FDD\u5B58");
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
    <template #header>{{ isNew ? '创建 OJ 考核' : '编辑 OJ 考核' }}</template>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="assessment-form">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" data-test="title" maxlength="120" show-word-limit />
      </el-form-item>
      <el-form-item label="说明" prop="description">
        <el-input v-model="form.description" data-test="description" type="textarea" :rows="5" maxlength="4000" show-word-limit />
      </el-form-item>
      <el-form-item label="方向" prop="directionId">
        <el-select v-model="form.directionId" data-test="direction" style="width: 240px" :disabled="!isNew">
          <el-option v-for="direction in directions.items" :key="direction.id" :label="direction.name" :value="direction.id" />
        </el-select>
        <span v-if="!isNew" class="form-hint">方向在创建后不可修改</span>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="开始时间" prop="startAt">
            <el-date-picker
              v-model="form.startAt"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ssZ"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="截止时间" prop="endAt">
            <el-date-picker
              v-model="form.endAt"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ssZ"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="允许语言" prop="allowedLanguages">
        <el-select v-model="form.allowedLanguages" multiple style="width: 100%">
          <el-option v-for="item in languageOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>

      <el-form-item label="考核积分">
        <div class="points-switch" data-test="points-switch">
          <el-switch v-model="form.pointsEnabled" />
          <span class="points-switch__hint">
            开启后考核关闭时按最终成绩发放积分：第一名 20 分，其余按成绩占第一名的比例折算（并列第一同分，0 分不发）。
          </span>
        </div>
      </el-form-item>

      <el-form-item label="混合条目（程序题 + 客观题，顺序即试卷题号）">
        <div class="item-editor">
          <div class="item-sources">
            <el-select
              v-model="selectedProgram"
              data-test="source-program"
              placeholder="程序题库"
              filterable
              style="width: 300px"
            >
              <el-option
                v-for="problem in problems"
                :key="problem.id"
                :label="programLabel(problem)"
                :value="problem.id"
              />
            </el-select>
            <el-button data-test="add-program" @click="addItem('PROGRAM')">添加程序题</el-button>
            <el-select
              v-model="selectedQuiz"
              data-test="source-quiz"
              placeholder="客观题库"
              filterable
              style="width: 300px"
            >
              <el-option
                v-for="question in quizzes"
                :key="question.id"
                :label="quizLabel(question)"
                :value="question.id"
              />
            </el-select>
            <el-button data-test="add-quiz" @click="addItem('QUIZ')">添加客观题</el-button>
          </div>

          <el-table v-if="items.length" :data="items" class="item-table">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column label="类型" width="90">
              <template #default="{ row }">
                <el-tag :type="row.type === 'PROGRAM' ? 'primary' : 'warning'" effect="plain">
                  {{ row.type === 'PROGRAM' ? '程序' : '客观' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="label" label="题目" min-width="260" show-overflow-tooltip />
            <el-table-column label="分值" width="150">
              <template #default="{ $index }">
                <el-input-number
                  v-model="items[$index].score"
                  :data-test="`score-${$index}`"
                  :min="1"
                  :max="100"
                  :step="5"
                  controls-position="right"
                  style="width: 120px"
                />
              </template>
            </el-table-column>
            <el-table-column label="排序" width="130">
              <template #default="{ $index }">
                <el-button
                  link
                  :data-test="`move-up-${$index}`"
                  :disabled="$index === 0"
                  @click="move($index, -1)"
                >
                  上移
                </el-button>
                <el-button
                  link
                  :data-test="`move-down-${$index}`"
                  :disabled="$index === items.length - 1"
                  @click="move($index, 1)"
                >
                  下移
                </el-button>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80">
              <template #default="{ $index }">
                <el-button link type="danger" :data-test="`remove-${$index}`" @click="remove($index)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="item-empty">尚未挂题：从上方两个题库选择题目添加。</div>
          <div class="item-total">合计 {{ totalScore }} 分（每题 1–100）</div>
        </div>
      </el-form-item>

      <div class="form-actions">
        <el-button data-test="save" type="primary" :loading="saving" @click="save">保存草稿</el-button>
        <el-button @click="router.back()">取消</el-button>
      </div>
    </el-form>
  </el-card>
</template>

<style scoped>
.assessment-form {
  max-width: 860px;
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.item-editor {
  width: 100%;
}

.item-sources {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.item-table {
  width: 100%;
}

.item-empty {
  color: var(--el-text-color-secondary);
  padding: 8px 0;
}

.item-total {
  margin-top: 10px;
  font-weight: 600;
}

.points-switch {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.points-switch__hint {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.form-hint {
  margin-left: 12px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
