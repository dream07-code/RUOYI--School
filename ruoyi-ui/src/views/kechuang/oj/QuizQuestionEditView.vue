<script setup>
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { createQuizQuestion, getQuizQuestion, updateQuizQuestion } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { optionLetter } from "@/components/kechuang/quizMeta";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
const route = useRoute();
const router = useRouter();
const questionId = computed(
  () => typeof route.params.questionId === "string" ? route.params.questionId : null
);
const isNew = computed(() => questionId.value === null);
const question = ref(null);
const loading = ref(false);
const saving = ref(false);
const formRef = ref();
const type = ref("SINGLE_CHOICE");
const stem = ref("");
const options = ref(["", "", "", ""]);
const singleAnswer = ref("");
const multiAnswer = ref([]);
const trueFalseAnswer = ref("");
const fillAnswers = ref("");
const analysis = ref("");
const tagsText = ref("");
const rules = {
  stem: [{ required: true, message: "\u8BF7\u8F93\u5165\u9898\u5E72", trigger: "blur" }]
};
const isChoice = computed(() => type.value === "SINGLE_CHOICE" || type.value === "MULTI_CHOICE");
const letterCount = computed(() => Math.max(2, options.value.filter((o) => o.trim()).length || 0));
const letters = computed(() => Array.from({ length: letterCount.value }, (_, i) => optionLetter(i)));
const locked = computed(() => !isNew.value && question.value?.status !== "DRAFT");
function switchType(next) {
  type.value = next;
  singleAnswer.value = "";
  multiAnswer.value = [];
  trueFalseAnswer.value = "";
}
function addOption() {
  if (options.value.length < 6) options.value.push("");
}
function removeOption(index) {
  if (options.value.length > 2) options.value.splice(index, 1);
}
function buildPayload() {
  const trimmedOptions = options.value.map((o) => o.trim());
  const nonBlank = trimmedOptions.filter((o) => o.length > 0);
  let answer = null;
  if (type.value === "SINGLE_CHOICE") {
    if (nonBlank.length < 2 || nonBlank.length > 6) {
      ElMessage.warning("\u9009\u62E9\u9898\u9700\u8981 2\u20136 \u4E2A\u975E\u7A7A\u9009\u9879");
      return null;
    }
    if (!singleAnswer.value || letters.value.indexOf(singleAnswer.value) < 0) {
      ElMessage.warning("\u8BF7\u9009\u62E9\u7B54\u6848");
      return null;
    }
    answer = singleAnswer.value;
  } else if (type.value === "MULTI_CHOICE") {
    if (nonBlank.length < 2 || nonBlank.length > 6) {
      ElMessage.warning("\u9009\u62E9\u9898\u9700\u8981 2\u20136 \u4E2A\u975E\u7A7A\u9009\u9879");
      return null;
    }
    if (multiAnswer.value.length === 0) {
      ElMessage.warning("\u8BF7\u9009\u62E9\u7B54\u6848");
      return null;
    }
    answer = [...multiAnswer.value].sort();
  } else if (type.value === "TRUE_FALSE") {
    if (!trueFalseAnswer.value) {
      ElMessage.warning("\u8BF7\u9009\u62E9\u5BF9/\u9519");
      return null;
    }
    answer = trueFalseAnswer.value === "true";
  } else {
    const alternatives = fillAnswers.value.split("\n").map((line) => line.trim()).filter((line) => line.length > 0);
    if (alternatives.length === 0) {
      ElMessage.warning("\u8BF7\u81F3\u5C11\u586B\u5199\u4E00\u4E2A\u5907\u9009\u7B54\u6848");
      return null;
    }
    answer = alternatives;
  }
  return {
    stem: stem.value.trim(),
    options: isChoice.value ? nonBlank : null,
    answer,
    analysis: analysis.value.trim() || null,
    tags: tagsText.value.split(/[、,，]/).map((tag) => tag.trim()).filter((tag) => tag.length > 0)
  };
}
async function save() {
  if (locked.value || saving.value) return;
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  const base = buildPayload();
  if (!base) return;
  saving.value = true;
  try {
    if (isNew.value) {
      await createQuizQuestion({ type: type.value, ...base }, newIdempotencyKey());
    } else {
      await updateQuizQuestion(questionId.value, base);
    }
    ElMessage.success(isNew.value ? "\u5DF2\u521B\u5EFA\u5BA2\u89C2\u9898" : "\u5DF2\u4FDD\u5B58\u5BA2\u89C2\u9898");
    void router.push({ name: "oj-quiz-bank" });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    saving.value = false;
  }
}
async function load() {
  if (isNew.value) return;
  loading.value = true;
  try {
    question.value = await getQuizQuestion(questionId.value);
    const found = question.value;
    type.value = found.type;
    stem.value = found.stem;
    if (Array.isArray(found.options) && found.type !== "TRUE_FALSE" && found.type !== "FILL_BLANK") {
      options.value = found.options.length >= 2 ? [...found.options] : [...found.options, ...Array(2 - found.options.length).fill("")];
    }
    if (found.type === "SINGLE_CHOICE") singleAnswer.value = found.answer;
    else if (found.type === "MULTI_CHOICE") multiAnswer.value = [...found.answer];
    else if (found.type === "TRUE_FALSE") trueFalseAnswer.value = found.answer ? "true" : "false";
    else fillAnswers.value = found.answer.join("\n");
    analysis.value = found.analysis ?? "";
    tagsText.value = found.tags.join("\u3001");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
onMounted(load);
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <span>{{ isNew ? '创建客观题' : '编辑客观题' }}</span>
    </template>

    <el-form ref="formRef" :model="{ stem }" :rules="rules" label-width="90px" style="max-width: 720px">
      <el-form-item label="题型">
        <el-radio-group :model-value="type" :disabled="!isNew" @update:model-value="switchType">
          <el-radio-button value="SINGLE_CHOICE">单选</el-radio-button>
          <el-radio-button value="MULTI_CHOICE">多选</el-radio-button>
          <el-radio-button value="TRUE_FALSE">判断</el-radio-button>
          <el-radio-button value="FILL_BLANK">填空</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="题干" prop="stem">
        <el-input
          v-model="stem"
          data-test="stem"
          type="textarea"
          :rows="3"
          maxlength="2000"
          show-word-limit
          placeholder="题干支持换行；填空位置用____表示"
        />
      </el-form-item>

      <template v-if="isChoice">
        <el-form-item
          v-for="(_, index) in options"
          :key="index"
          :label="`选项 ${optionLetter(index)}`"
        >
          <div class="option-row">
            <el-input
              v-model="options[index]"
              :data-test="`option-${index}`"
              :placeholder="`选项 ${optionLetter(index)} 内容`"
              maxlength="500"
            />
            <el-button
              v-if="options.length > 2"
              link
              type="danger"
              @click="removeOption(index)"
            >
              删除
            </el-button>
          </div>
        </el-form-item>
        <el-form-item v-if="options.length < 6" label=" ">
          <el-button @click="addOption">加一个选项</el-button>
        </el-form-item>
        <el-form-item label="答案">
          <el-radio-group v-if="type === 'SINGLE_CHOICE'" v-model="singleAnswer">
            <el-radio v-for="letter in letters" :key="letter" :value="letter">{{ letter }}</el-radio>
          </el-radio-group>
          <el-checkbox-group v-else v-model="multiAnswer">
            <el-checkbox v-for="letter in letters" :key="letter" :value="letter">{{ letter }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </template>

      <el-form-item v-else-if="type === 'TRUE_FALSE'" label="答案">
        <el-radio-group v-model="trueFalseAnswer">
          <el-radio-button value="true">对</el-radio-button>
          <el-radio-button value="false">错</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item v-else label="备选答案">
        <el-input
          v-model="fillAnswers"
          data-test="fill-answers"
          type="textarea"
          :rows="3"
          placeholder="一行一个可接受的答案；比对时忽略首尾空格、区分大小写"
        />
      </el-form-item>

      <el-form-item label="解析">
        <el-input
          v-model="analysis"
          type="textarea"
          :rows="2"
          maxlength="1000"
          placeholder="考核结束后随对错明细展示给学生（可空）"
        />
      </el-form-item>
      <el-form-item label="标签">
        <el-input v-model="tagsText" data-test="tags" placeholder="用、或,分隔（可空）" />
      </el-form-item>
      <el-form-item>
        <el-button data-test="save" type="primary" :loading="saving" :disabled="locked" @click="save">
          保存
        </el-button>
        <el-button @click="router.back()">返回</el-button>
      </el-form-item>
    </el-form>
    <el-alert
      v-if="locked"
      class="locked-tip"
      type="info"
      :closable="false"
      title="该题已发布或停用，仅 DRAFT 状态可编辑"
    />
  </el-card>
</template>

<style scoped>
.option-row {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.locked-tip {
  margin-top: 12px;
  max-width: 720px;
}
</style>
