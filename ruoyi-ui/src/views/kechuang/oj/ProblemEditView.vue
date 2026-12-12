<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  createAssessmentProblem,
  deleteAssessmentProblem,
  getAssessmentProblem,
  getAssessmentProblemTestCases,
  retireAssessmentProblem,
  updateAssessmentProblem
} from "@/api/kechuang/modules/oj";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { languageLabel } from "@/components/kechuang/ojMeta";
import {
  buildCreateProblemPayload,
  buildUpdateProblemPayload,
  validateFunctionProblemForm,
  validateProblemTestCaseForm
} from "./problemPayload";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { ArrowDown, ArrowUp, Delete, Plus } from "@element-plus/icons-vue";
const route = useRoute();
const router = useRouter();
const problemId = computed(
  () => typeof route.params.problemId === "string" ? route.params.problemId : null
);
const isNew = computed(() => problemId.value === null);
const problem = ref(null);
const loading = ref(false);
const saving = ref(false);
const retiring = ref(false);
const deleting = ref(false);
const formRef = ref();
const form = reactive({
  title: "",
  summary: "",
  description: "",
  inputFormat: "",
  outputFormat: "",
  difficulty: "EASY",
  tagsText: "",
  timeLimitMs: 1e3,
  memoryLimitKb: 131072,
  allowedLanguages: ["java", "python"],
  judgeMode: "FUNCTION",
  functionName: "",
  parameterTypes: ["int"],
  returnType: "int",
  examples: [{ input: "", output: "", explanation: "" }],
  assessmentTestCases: [{ input: "", expectedOutput: "" }],
  practiceTestCases: []
});
const rules = {
  title: [{ required: true, message: "\u8BF7\u8F93\u5165\u9898\u76EE\u6807\u9898", trigger: "blur" }],
  summary: [{ required: true, message: "\u8BF7\u8F93\u5165\u6458\u8981", trigger: "blur" }],
  description: [{ required: true, message: "\u8BF7\u8F93\u5165\u9898\u9762", trigger: "blur" }],
  inputFormat: [{ required: true, message: "\u8BF7\u8F93\u5165\u8F93\u5165\u683C\u5F0F", trigger: "blur" }],
  outputFormat: [{ required: true, message: "\u8BF7\u8F93\u5165\u8F93\u51FA\u683C\u5F0F", trigger: "blur" }],
  difficulty: [{ required: true, message: "\u8BF7\u9009\u62E9\u96BE\u5EA6", trigger: "change" }],
  timeLimitMs: [{ required: true, type: "number", min: 1, message: "\u8BF7\u8F93\u5165\u65F6\u95F4\u9650\u5236", trigger: "change" }],
  memoryLimitKb: [{ required: true, type: "number", min: 1024, message: "\u8BF7\u8F93\u5165\u5185\u5B58\u9650\u5236", trigger: "change" }],
  allowedLanguages: [{ required: true, type: "array", message: "\u8BF7\u9009\u62E9\u5141\u8BB8\u8BED\u8A00", trigger: "change" }]
};
const languageOptions = ["java", "python", "cpp", "javascript", "go", "rust"].map(
  (value) => ({ value, label: languageLabel(value) })
);
const functionTypeOptions = [
  { value: "int", label: "int" },
  { value: "long", label: "long" },
  { value: "bool", label: "bool" },
  { value: "string", label: "string" },
  { value: "int[]", label: "int[]" },
  { value: "long[]", label: "long[]" },
  { value: "string[]", label: "string[]" },
  { value: "int[][]", label: "int[][]" }
];
function addParameter() {
  if (form.parameterTypes.length >= 4) return;
  form.parameterTypes.push("int");
}
function removeParameter(index) {
  form.parameterTypes.splice(index, 1);
}
async function load() {
  if (isNew.value) return;
  loading.value = true;
  try {
    const [loadedProblem, testCases] = await Promise.all([
      getAssessmentProblem(problemId.value),
      getAssessmentProblemTestCases(problemId.value)
    ]);
    problem.value = loadedProblem;
    form.title = problem.value.title;
    form.summary = problem.value.summary;
    form.description = problem.value.description;
    form.inputFormat = problem.value.inputFormat;
    form.outputFormat = problem.value.outputFormat;
    form.difficulty = problem.value.difficulty;
    form.tagsText = problem.value.tags.join(", ");
    form.timeLimitMs = problem.value.timeLimitMs;
    form.memoryLimitKb = problem.value.memoryLimitKb;
    form.allowedLanguages = [...problem.value.allowedLanguages];
    form.judgeMode = problem.value.judgeMode;
    form.functionName = problem.value.functionName ?? "";
    form.parameterTypes = problem.value.parameterTypes ?? [];
    form.returnType = problem.value.returnType ?? "int";
    form.examples = problem.value.examples.map((item) => ({
      input: item.input,
      output: item.output,
      explanation: item.explanation ?? ""
    }));
    if (form.examples.length === 0) form.examples.push({ input: "", output: "", explanation: "" });
    form.assessmentTestCases = testCases.assessmentTestCases.map((item) => ({
      input: item.input,
      expectedOutput: item.expectedOutput
    }));
    if (form.assessmentTestCases.length === 0) {
      form.assessmentTestCases.push({ input: "", expectedOutput: "" });
    }
    form.practiceTestCases = testCases.practiceTestCases.map((item) => ({
      input: item.input,
      expectedOutput: item.expectedOutput
    }));
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  const testCaseError = validateProblemTestCaseForm(
    form.assessmentTestCases,
    form.practiceTestCases
  );
  if (testCaseError) {
    ElMessage.warning(testCaseError);
    return;
  }
  const functionError = validateFunctionProblemForm(form);
  if (functionError) {
    ElMessage.warning(functionError);
    return;
  }
  saving.value = true;
  try {
    if (isNew.value) {
      const created = await createAssessmentProblem(
        buildCreateProblemPayload(form),
        newIdempotencyKey()
      );
      ElMessage.success("\u9898\u76EE\u8349\u7A3F\u5DF2\u521B\u5EFA");
      void router.replace({ name: "oj-problem-detail", params: { problemId: created.id } });
      return;
    }
    const payload = buildUpdateProblemPayload(problem.value.version, form);
    const updated = await updateAssessmentProblem(problem.value.id, payload);
    ElMessage.success("\u9898\u76EE\u5DF2\u4FDD\u5B58");
    void router.replace({ name: "oj-problem-detail", params: { problemId: updated.id } });
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u9898\u76EE\u5DF2\u88AB\u4ED6\u4EBA\u66F4\u65B0\uFF0C\u5DF2\u5237\u65B0\u8868\u5355");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    saving.value = false;
  }
}
async function retire() {
  if (!problem.value) return;
  retiring.value = true;
  try {
    await retireAssessmentProblem(
      problem.value.id,
      { version: problem.value.version },
      newIdempotencyKey()
    );
    ElMessage.success("\u9898\u76EE\u5DF2\u9000\u5F79");
    await load();
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u9898\u76EE\u7248\u672C\u5DF2\u53D8\u5316\uFF0C\u5DF2\u5237\u65B0");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    retiring.value = false;
  }
}
async function remove() {
  if (!problem.value) return;
  const confirmed = await ElMessageBox.confirm(
    "\u5220\u9664\u540E\u9898\u76EE\u53CA\u5176\u6D4B\u8BD5\u70B9\u5C06\u88AB\u5F7B\u5E95\u79FB\u9664\uFF0C\u65E0\u6CD5\u6062\u590D\uFF1B\u88AB\u8003\u6838\u5F15\u7528\u6216\u5DF2\u6709\u63D0\u4EA4\u8BB0\u5F55\u7684\u9898\u76EE\u65E0\u6CD5\u5220\u9664\u3002",
    "\u786E\u8BA4\u5220\u9664\u9898\u76EE\uFF1F",
    { type: "warning", confirmButtonText: "\u786E\u8BA4\u5220\u9664", cancelButtonText: "\u53D6\u6D88" }
  ).then(() => true).catch(() => false);
  if (!confirmed) return;
  deleting.value = true;
  try {
    await deleteAssessmentProblem(
      problem.value.id,
      { version: problem.value.version },
      newIdempotencyKey()
    );
    ElMessage.success("\u9898\u76EE\u5DF2\u5220\u9664");
    void router.replace({ name: "oj-problems" });
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u9898\u76EE\u7248\u672C\u5DF2\u53D8\u5316\uFF0C\u5DF2\u5237\u65B0");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    deleting.value = false;
  }
}
function addExample() {
  form.examples.push({ input: "", output: "", explanation: "" });
}
function removeExample(index) {
  if (form.examples.length <= 1) return;
  form.examples.splice(index, 1);
}
function testCasesOf(kind) {
  return kind === "assessment" ? form.assessmentTestCases : form.practiceTestCases;
}
function addTestCase(kind) {
  testCasesOf(kind).push({ input: "", expectedOutput: "" });
}
function removeTestCase(kind, index) {
  const rows = testCasesOf(kind);
  if (kind === "assessment" && rows.length <= 1) return;
  rows.splice(index, 1);
}
function moveTestCase(kind, index, offset) {
  const rows = testCasesOf(kind);
  const target = index + offset;
  if (target < 0 || target >= rows.length) return;
  const current = rows[index];
  const other = rows[target];
  if (!current || !other) return;
  rows[index] = other;
  rows[target] = current;
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <div class="page__header">
        <span>{{ isNew ? '创建 OJ 题目' : '编辑 OJ 题目' }}</span>
        <div class="header-actions">
          <el-button
            v-if="!isNew && problem?.status !== 'RETIRED'"
            type="danger"
            plain
            :loading="retiring"
            @click="retire"
          >
            退役题目
          </el-button>
          <el-button v-if="!isNew" type="danger" :loading="deleting" @click="remove">
            删除题目
          </el-button>
        </div>
      </div>
    </template>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="problem-form">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" maxlength="120" show-word-limit />
      </el-form-item>
      <el-form-item label="摘要" prop="summary">
        <el-input v-model="form.summary" maxlength="200" show-word-limit />
      </el-form-item>
      <el-form-item label="题面" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="7" maxlength="12000" show-word-limit />
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="输入格式" prop="inputFormat">
            <el-input v-model="form.inputFormat" type="textarea" :rows="3" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="输出格式" prop="outputFormat">
            <el-input v-model="form.outputFormat" type="textarea" :rows="3" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="示例">
        <div class="examples">
          <div v-for="(item, index) in form.examples" :key="index" class="example-card">
            <div class="example-header">
              <span>示例 {{ index + 1 }}</span>
              <el-button
                v-if="form.examples.length > 1"
                link
                type="danger"
                :icon="Delete"
                @click="removeExample(index)"
              >
                删除
              </el-button>
            </div>
            <el-input v-model="item.input" type="textarea" :rows="2" placeholder="输入" />
            <el-input v-model="item.output" type="textarea" :rows="2" placeholder="输出" class="example-output" />
            <el-input v-model="item.explanation" placeholder="说明（可选）" />
          </div>
          <el-button :icon="Plus" @click="addExample">添加示例</el-button>
        </div>
      </el-form-item>

      <el-form-item label="判题方式">
        <div class="judge-mode">
          <div class="judge-mode__head">
            <el-tag v-if="form.judgeMode === 'FUNCTION'" type="success" effect="plain">
              函数传参（力扣风格）
            </el-tag>
            <el-tag v-else type="warning" effect="plain">命令行读写（存量旧模式）</el-tag>
          </div>
          <div v-if="form.judgeMode === 'FUNCTION'" class="signature">
            <el-input
              v-model="form.functionName"
              class="signature__name"
              maxlength="64"
              placeholder="函数名，如 fib"
            />
            <span class="signature__arrow">(</span>
            <div class="signature__params">
              <div v-for="(_, index) in form.parameterTypes" :key="index" class="signature__param">
                <el-select v-model="form.parameterTypes[index]" class="signature__type">
                  <el-option
                    v-for="option in functionTypeOptions"
                    :key="option.value"
                    :label="option.label"
                    :value="option.value"
                  />
                </el-select>
                <el-button
                  link
                  type="danger"
                  :icon="Delete"
                  aria-label="删除参数"
                  @click="removeParameter(index)"
                />
              </div>
              <el-button
                link
                :icon="Plus"
                :disabled="form.parameterTypes.length >= 4"
                @click="addParameter"
              >
                参数
              </el-button>
            </div>
            <span class="signature__arrow">) →</span>
            <el-select v-model="form.returnType" class="signature__type">
              <el-option
                v-for="option in functionTypeOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value"
              />
            </el-select>
          </div>
          <p class="judge-mode__hint">
            {{
              form.judgeMode === 'FUNCTION'
                ? '学员只写函数，判题时系统按签名把测试点参数传进去并比对返回值。测试点输入填写 JSON 参数数组，例如 [10] 或 [[2,7,11,15],9]。新建题目统一为函数传参模式。'
                : '学员按标准输入输出写完整程序，测试点输入即程序的标准输入。这是历史存量题目，新建题目已统一为函数传参模式。'
            }}
          </p>
        </div>
      </el-form-item>

      <el-form-item label="正式考核测试点">
        <div class="test-case-section">
          <el-alert
            type="warning"
            :closable="false"
            show-icon
            title="此测试点在正式考核中对学员隐藏"
            description="正式考核判题只使用本组测试点；题库练习不会读取本组数据。"
          />
          <div
            v-for="(item, index) in form.assessmentTestCases"
            :key="`assessment-${index}`"
            class="test-case-card"
          >
            <div class="test-case-header">
              <strong>隐藏测试点 {{ index + 1 }}</strong>
              <div class="test-case-actions">
                <el-button
                  link
                  :icon="ArrowUp"
                  :disabled="index === 0"
                  aria-label="上移"
                  @click="moveTestCase('assessment', index, -1)"
                />
                <el-button
                  link
                  :icon="ArrowDown"
                  :disabled="index === form.assessmentTestCases.length - 1"
                  aria-label="下移"
                  @click="moveTestCase('assessment', index, 1)"
                />
                <el-button
                  link
                  type="danger"
                  :icon="Delete"
                  :disabled="form.assessmentTestCases.length <= 1"
                  @click="removeTestCase('assessment', index)"
                >
                  删除
                </el-button>
              </div>
            </div>
            <el-input
              v-model="item.input"
              type="textarea"
              :rows="3"
              :placeholder="form.judgeMode === 'FUNCTION' ? '参数（JSON 数组），如 [10]' : '输入（无输入时留空）'"
            />
            <el-input
              v-model="item.expectedOutput"
              type="textarea"
              :rows="3"
              :placeholder="form.judgeMode === 'FUNCTION' ? '返回值，如 55 或 [1,2]' : '期望输出'"
              class="test-case-output"
            />
          </div>
          <el-button
            :icon="Plus"
            :disabled="form.assessmentTestCases.length >= 100"
            @click="addTestCase('assessment')"
          >
            添加正式考核测试点
          </el-button>
        </div>
      </el-form-item>

      <el-form-item label="题库练习测试点">
        <div class="test-case-section">
          <el-alert
            type="success"
            :closable="false"
            show-icon
            title="仅用于题库练习"
            description="练习模式会向学员展示本组输入和期望输出；正式考核不会使用本组数据。"
          />
          <div v-if="form.practiceTestCases.length === 0" class="test-case-empty">
            暂无练习测试点。学员仍可提交正式考核代码，但无法在练习模式查看样例测试点。
          </div>
          <div
            v-for="(item, index) in form.practiceTestCases"
            :key="`practice-${index}`"
            class="test-case-card"
          >
            <div class="test-case-header">
              <strong>练习测试点 {{ index + 1 }}</strong>
              <div class="test-case-actions">
                <el-button
                  link
                  :icon="ArrowUp"
                  :disabled="index === 0"
                  aria-label="上移"
                  @click="moveTestCase('practice', index, -1)"
                />
                <el-button
                  link
                  :icon="ArrowDown"
                  :disabled="index === form.practiceTestCases.length - 1"
                  aria-label="下移"
                  @click="moveTestCase('practice', index, 1)"
                />
                <el-button link type="danger" :icon="Delete" @click="removeTestCase('practice', index)">
                  删除
                </el-button>
              </div>
            </div>
            <el-input
              v-model="item.input"
              type="textarea"
              :rows="3"
              :placeholder="form.judgeMode === 'FUNCTION' ? '参数（JSON 数组），如 [10]' : '输入（无输入时留空）'"
            />
            <el-input
              v-model="item.expectedOutput"
              type="textarea"
              :rows="3"
              :placeholder="form.judgeMode === 'FUNCTION' ? '返回值，如 55 或 [1,2]' : '期望输出'"
              class="test-case-output"
            />
          </div>
          <el-button
            :icon="Plus"
            :disabled="form.practiceTestCases.length >= 100"
            @click="addTestCase('practice')"
          >
            添加练习测试点
          </el-button>
        </div>
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="form.difficulty" style="width: 100%">
              <el-option label="简单" value="EASY" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="时间限制（ms）" prop="timeLimitMs">
            <el-input-number v-model="form.timeLimitMs" :min="1" :max="60000" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="内存限制（KB）" prop="memoryLimitKb">
            <el-input-number v-model="form.memoryLimitKb" :min="1024" :max="2097152" :step="1024" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="标签（逗号分隔）">
        <el-input v-model="form.tagsText" placeholder="数组, 哈希" />
      </el-form-item>
      <el-form-item label="允许语言" prop="allowedLanguages">
        <el-select v-model="form.allowedLanguages" multiple style="width: 100%">
          <el-option v-for="item in languageOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <div class="form-actions">
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
        <el-button @click="router.back()">取消</el-button>
      </div>
    </el-form>
  </el-card>
</template>

<style scoped>
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.problem-form {
  max-width: 920px;
}

.page__header .header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.judge-mode {
  width: 100%;
}

.judge-mode__head {
  margin-bottom: 2px;
}

.judge-mode__hint {
  margin: 8px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.signature {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  flex-wrap: wrap;
}

.signature__name {
  width: 180px;
}

.signature__params {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.signature__param {
  display: flex;
  align-items: center;
  gap: 2px;
}

.signature__type {
  width: 110px;
}

.signature__arrow {
  color: var(--el-text-color-secondary);
}

.examples {
  display: flex;
  width: 100%;
  flex-direction: column;
  gap: 12px;
}

.example-card {
  width: 100%;
  padding: 14px;
  border: 1px solid var(--app-border);
  border-radius: 7px;
  background: var(--app-surface-soft);
}

.example-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.example-output {
  margin: 8px 0;
}

.test-case-section {
  display: flex;
  width: 100%;
  flex-direction: column;
  gap: 12px;
}

.test-case-card {
  width: 100%;
  padding: 14px;
  border: 1px solid var(--app-border);
  border-radius: 7px;
  background: var(--app-surface-soft);
}

.test-case-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.test-case-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

.test-case-output {
  margin-top: 8px;
}

.test-case-empty {
  padding: 14px;
  border: 1px dashed var(--app-border);
  border-radius: 7px;
  color: var(--app-text-secondary);
  background: var(--app-surface-soft);
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}
</style>
