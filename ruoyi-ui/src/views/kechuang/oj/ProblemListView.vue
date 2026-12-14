<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  deleteAssessmentProblem,
  importAssessmentProblems,
  listAssessmentProblems
} from "@/api/kechuang/modules/oj";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { readOjImportFile } from "@/utils/kechuang/ojImport";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { difficultyMetaLabel, languageLabel, problemStatusMeta } from "@/components/kechuang/ojMeta";
import { Delete, Edit, MagicStick, Plus, Search, Trophy, Upload, View } from "@element-plus/icons-vue";
import AiProblemDialog from "./AiProblemDialog.vue";
const router = useRouter();
const auth = useAuthStore();
const data = ref(null);
const loading = ref(false);
const status = ref("");
const difficulty = ref("");
const keyword = ref("");
const appliedKeyword = ref("");
const page = ref(1);
const PAGE_SIZE = 20;
const total = ref(0);
const mineOnly = ref(false);
const aiDialogVisible = ref(false);
const importInput = ref();
const importVisible = ref(false);
const importing = ref(false);
const importFileName = ref("");
const importPreview = ref(null);
const importApiErrors = ref([]);
const canManage = computed(() => auth.isAdmin || auth.isLeader);
const canUseAi = computed(() => auth.isStudent);
const items = computed(() => data.value?.items ?? []);
async function load() {
  loading.value = true;
  try {
    const query = { page: page.value, size: PAGE_SIZE };
    if (canUseAi.value && mineOnly.value) query.mine = true;
    if (canManage.value && status.value) query.status = status.value;
    if (difficulty.value) query.difficulty = difficulty.value;
    if (appliedKeyword.value) query.keyword = appliedKeyword.value;
    const result = await listAssessmentProblems(query);
    data.value = result;
    total.value = result.total ?? result.items.length;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function reloadFromFirstPage() {
  page.value = 1;
  void load();
}
function search() {
  appliedKeyword.value = keyword.value.trim();
  reloadFromFirstPage();
}
function clearSearch() {
  keyword.value = "";
  appliedKeyword.value = "";
  reloadFromFirstPage();
}
function changePage(next) {
  page.value = next;
  void load();
}
watch([status, difficulty, mineOnly], () => {
  reloadFromFirstPage();
});
function goDetail(row) {
  void router.push({ name: "oj-problem-detail", params: { problemId: row.id } });
}
function openAiDialog() {
  aiDialogVisible.value = true;
}
function handleGenerated(problemId) {
  if (mineOnly.value) {
    void load();
  }
  void router.push({ name: "oj-problem-detail", params: { problemId } });
}
async function removeProblem(row) {
  const confirmed = await ElMessageBox.confirm(
    "\u5220\u9664\u540E\u9898\u76EE\u53CA\u5176\u6D4B\u8BD5\u70B9\u5C06\u88AB\u5F7B\u5E95\u79FB\u9664\uFF0C\u65E0\u6CD5\u6062\u590D\uFF1B\u88AB\u8003\u6838\u5F15\u7528\u6216\u5DF2\u6709\u63D0\u4EA4\u8BB0\u5F55\u7684\u9898\u76EE\u65E0\u6CD5\u5220\u9664\u3002",
    "\u786E\u8BA4\u5220\u9664\u9898\u76EE\uFF1F",
    { type: "warning", confirmButtonText: "\u786E\u8BA4\u5220\u9664", cancelButtonText: "\u53D6\u6D88" }
  ).then(() => true).catch(() => false);
  if (!confirmed) return;
  try {
    await deleteAssessmentProblem(row.id, { version: row.version }, newIdempotencyKey());
    ElMessage.success("\u9898\u76EE\u5DF2\u5220\u9664");
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
function chooseImportFile() {
  importInput.value?.click();
}
async function handleImportFile(event) {
  const input = event.target;
  const file = input.files?.[0];
  if (!file) return;
  importFileName.value = file.name;
  importApiErrors.value = [];
  try {
    importPreview.value = await readOjImportFile(file);
    importVisible.value = true;
    if (importPreview.value.errors.length > 0) {
      ElMessage.warning("\u6587\u4EF6\u672A\u901A\u8FC7\u672C\u5730\u6821\u9A8C\uFF0C\u8BF7\u67E5\u770B\u9884\u89C8\u9519\u8BEF");
    }
  } catch {
    importPreview.value = { payload: null, errors: [{ index: 0, code: "INVALID_JSON" }] };
    importVisible.value = true;
    ElMessage.warning("\u6587\u4EF6\u8BFB\u53D6\u5931\u8D25");
  } finally {
    input.value = "";
  }
}
function importErrorMessage(code) {
  switch (code) {
    case "INVALID_JSON":
      return "JSON \u683C\u5F0F\u9519\u8BEF";
    case "INVALID_IMPORT":
      return "\u5BFC\u5165\u7ED3\u6784\u5FC5\u987B\u662F problems \u6570\u7EC4";
    case "INVALID_PROBLEM":
      return "\u9898\u76EE\u5B57\u6BB5\u6216\u6D4B\u8BD5\u70B9\u4E0D\u5408\u6CD5";
    case "DUPLICATE_TITLE":
      return "\u5B58\u5728\u91CD\u590D\u6807\u9898";
    case "TOO_MANY_PROBLEMS":
      return "\u5355\u6B21\u6700\u591A\u5BFC\u5165 100 \u9053\u9898";
    case "REQUEST_TOO_LARGE":
      return "\u8BF7\u6C42\u4E0D\u80FD\u8D85\u8FC7 5 MB";
    default:
      return "\u5BFC\u5165\u6821\u9A8C\u5931\u8D25";
  }
}
async function confirmImport() {
  const payload = importPreview.value?.payload;
  if (!payload) return;
  importing.value = true;
  importApiErrors.value = [];
  try {
    await importAssessmentProblems(payload, newIdempotencyKey());
    ElMessage.success(`\u5DF2\u5BFC\u5165 ${payload.problems.length} \u9053\u9898\u76EE`);
    importVisible.value = false;
    importPreview.value = null;
    importFileName.value = "";
    await load();
  } catch (error) {
    const apiError = toApiError(error);
    const body = apiError.body;
    importApiErrors.value = body?.data?.errors ?? [];
    importPreview.value = null;
    ElMessage.error(importApiErrors.value[0] ? importErrorMessage(importApiErrors.value[0].code) : describeError(apiError));
  } finally {
    importing.value = false;
  }
}
onMounted(load);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="page__header">
        <span>OJ 题库</span>
        <div class="header-actions">
          <input
            ref="importInput"
            type="file"
            accept=".json,application/json"
            data-test="import-input"
            class="import-input"
            @change="handleImportFile"
          />
          <el-button v-if="canManage" :icon="Upload" @click="chooseImportFile">批量导入</el-button>
          <el-button v-if="canManage" type="primary" :icon="Plus" @click="router.push({ name: 'oj-problem-new' })">
            创建题目
          </el-button>
        </div>
      </div>
    </template>

    <el-alert
      class="page__notice"
      type="info"
      :closable="false"
      show-icon
      title="本题库采用函数传参（力扣风格）判题"
      description="学生只需实现题目指定的函数，无需处理标准输入输出；历史命令行读写题目仍可正常练习与判题。"
    />

    <el-form inline class="page__filter">
      <el-form-item v-if="canManage" label="状态">
        <el-select v-model="status" clearable placeholder="全部" style="width: 130px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已退役" value="RETIRED" />
        </el-select>
      </el-form-item>
      <el-form-item label="难度">
        <el-select v-model="difficulty" clearable placeholder="全部" style="width: 120px">
          <el-option label="简单" value="EASY" />
          <el-option label="中等" value="MEDIUM" />
          <el-option label="困难" value="HARD" />
        </el-select>
      </el-form-item>
      <el-form-item label="搜索">
        <el-input
          v-model="keyword"
          data-test="problem-keyword"
          placeholder="标题/摘要/标签/题面，回车搜索"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="clearSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button data-test="problem-search" :icon="Search" @click="search">搜索</el-button>
      </el-form-item>
      <el-form-item v-if="canUseAi">
        <el-radio-group v-model="mineOnly" data-test="mine-toggle">
          <el-radio-button :value="false">全部题目</el-radio-button>
          <el-radio-button :value="true">我的题库</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="canUseAi">
        <el-button
          data-test="top100-entry"
          :icon="Trophy"
          @click="router.push({ name: 'oj-top100' })"
        >
          力扣 Top 100
        </el-button>
      </el-form-item>
      <el-form-item v-if="canUseAi">
        <el-button
          data-test="ai-generate"
          type="primary"
          :icon="MagicStick"
          @click="openAiDialog"
        >
          AI 出题
        </el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="items" row-key="id">
      <el-table-column prop="title" label="题目" min-width="230">
        <template #default="{ row }">
          <div class="problem-title-cell">
            <el-tooltip :content="row.title" placement="top" :show-after="300">
              <span class="problem-title-text">{{ row.title }}</span>
            </el-tooltip>
            <el-tag
              v-if="row.source === 'AI'"
              class="problem-source"
              size="small"
              type="success"
              effect="plain"
            >
              AI 生成
            </el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="summary" label="摘要" min-width="250" show-overflow-tooltip />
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
      <el-table-column label="标签" min-width="160">
        <template #default="{ row }">{{ row.tags.join('、') || '—' }}</template>
      </el-table-column>
      <el-table-column label="语言" min-width="170">
        <template #default="{ row }">{{ row.allowedLanguages.map(languageLabel).join('、') }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link type="primary" :icon="View" @click="goDetail(row)">查看</el-button>
          <el-button
            v-if="canManage"
            link
            type="primary"
            :icon="Edit"
            @click="router.push({ name: 'oj-problem-edit', params: { problemId: row.id } })"
          >
            编辑
          </el-button>
          <el-button
            v-if="canManage"
            link
            type="danger"
            :icon="Delete"
            :data-test="`delete-${row.id}`"
            @click="removeProblem(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        data-test="problem-pager"
        layout="total, prev, pager, next, jumper"
        :page-size="PAGE_SIZE"
        :total="total"
        :background="true"
        @current-change="changePage"
      />
    </div>

    <AiProblemDialog v-model="aiDialogVisible" @generated="handleGenerated" />

    <el-dialog v-model="importVisible" title="导入预览" width="640px">
      <div class="import-summary">
        <div>文件：{{ importFileName || '未选择' }}</div>
        <div v-if="importPreview?.payload">
          待导入：{{ importPreview.payload.problems.length }} 道题目
        </div>
        <div v-else class="import-errors">文件未通过校验，不会提交任何题目。</div>
      </div>
      <el-table v-if="importPreview?.payload" :data="importPreview.payload.problems" max-height="320">
        <el-table-column type="index" label="#" width="55" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="正式考核测试点" width="130">
          <template #default="{ row }">{{ row.assessmentTestCases?.length ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="练习测试点" width="110">
          <template #default="{ row }">{{ row.practiceTestCases?.length ?? 0 }}</template>
        </el-table-column>
      </el-table>
      <div v-if="importPreview?.errors.length" class="import-errors">
        <div v-for="item in importPreview.errors" :key="`${item.index}-${item.code}`">
          第 {{ item.index + 1 }} 题：{{ importErrorMessage(item.code) }}
        </div>
      </div>
      <div v-if="importApiErrors.length" class="import-errors">
        <div v-for="item in importApiErrors" :key="`${item.index}-${item.code}`">
          第 {{ item.index + 1 }} 题：{{ importErrorMessage(item.code) }}
        </div>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button
          data-test="confirm-import"
          type="primary"
          :loading="importing"
          :disabled="!importPreview?.payload"
          @click="confirmImport"
        >
          确认导入
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.import-input {
  display: none;
}

.import-summary {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 12px;
}

.import-errors {
  margin-top: 12px;
  color: var(--el-color-danger);
  line-height: 1.7;
}

.page__filter {
  margin-bottom: 16px;
}

.page__notice {
  margin-bottom: 16px;
}

.problem-source {
  flex: none;
  margin-left: 6px;
}

/*
 * 标题过长时省略号只吃掉标题，不能把「AI 生成」标签一起挤掉：
 * 用 flex + min-width:0，标签固定不收缩。
 */
.problem-title-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.problem-title-text {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
