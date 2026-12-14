<script setup>
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { ElMessage, ElMessageBox } from "element-plus";
import { listQuizQuestions, retireQuizQuestion } from "@/api/kechuang/modules/quiz";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { quizAnswerPreview } from "@/components/kechuang/quizMeta";
import { Edit, Plus, Upload } from "@element-plus/icons-vue";
import QuizQuestionImportDialog from "@/components/kechuang/quiz/QuizQuestionImportDialog.vue";
const router = useRouter();
const auth = useAuthStore();
// 与后端一致：学生只能读，写操作限学院管理员 / 方向负责人
const canManage = computed(() => auth.isAdmin || auth.isLeader);
const data = ref(null);
const loading = ref(false);
const type = ref("");
const status = ref("");
const keyword = ref("");
const importVisible = ref(false);
async function load() {
  loading.value = true;
  try {
    data.value = await listQuizQuestions({
      page: 1,
      size: 100,
      type: type.value || void 0,
      status: status.value || void 0,
      keyword: keyword.value.trim() || void 0
    });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function resetFilters() {
  type.value = "";
  status.value = "";
  keyword.value = "";
  void load();
}
async function retire(row) {
  try {
    await ElMessageBox.confirm(`\u505C\u7528\u300C${row.stem.slice(0, 24)}\u2026\u300D\uFF1F\u5DF2\u6302\u5165\u8003\u6838\u7684\u6761\u76EE\u5224\u5206\u4E0D\u53D7\u5F71\u54CD\u3002`, "\u505C\u7528\u5BA2\u89C2\u9898", {
      type: "warning"
    });
  } catch {
    return;
  }
  try {
    await retireQuizQuestion(row.id, newIdempotencyKey());
    ElMessage.success("\u5DF2\u505C\u7528");
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
onMounted(load);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="page__header">
        <span>客观题库</span>
        <div class="header-actions">
          <el-button v-if="canManage" :icon="Upload" @click="importVisible = true">批量导入</el-button>
          <el-button v-if="canManage" type="primary" :icon="Plus" @click="router.push({ name: 'oj-quiz-new' })">
            创建客观题
          </el-button>
        </div>
      </div>
    </template>

    <el-form inline class="page__filter">
      <el-form-item label="题型">
        <el-radio-group v-model="type" @change="load">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="SINGLE_CHOICE">单选</el-radio-button>
          <el-radio-button value="MULTI_CHOICE">多选</el-radio-button>
          <el-radio-button value="TRUE_FALSE">判断</el-radio-button>
          <el-radio-button value="FILL_BLANK">填空</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部" style="width: 130px" @change="load">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已停用" value="RETIRED" />
        </el-select>
      </el-form-item>
      <el-form-item label="搜索">
        <el-input
          v-model="keyword"
          data-test="keyword"
          placeholder="题干/标签"
          clearable
          style="width: 220px"
          @keyup.enter="load"
        />
      </el-form-item>
      <el-form-item>
        <el-button data-test="search" type="primary" @click="load">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="data?.items ?? []" row-key="id">
      <el-table-column label="题型" width="80">
        <template #default="{ row }">
          <el-tag :type="QUIZ_TYPE_META[row.type].type" effect="plain">
            {{ QUIZ_TYPE_META[row.type].label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="stem" label="题干" min-width="300" show-overflow-tooltip />
      <el-table-column label="答案" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ quizAnswerPreview(row) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="QUIZ_STATUS_META[row.status].type" effect="plain">
            {{ QUIZ_STATUS_META[row.status].label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标签" min-width="140">
        <template #default="{ row }">{{ row.tags.join('、') || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button
            v-if="canManage"
            link
            type="primary"
            :icon="Edit"
            @click="router.push({ name: 'oj-quiz-edit', params: { questionId: row.id } })"
          >
            编辑
          </el-button>
          <el-button
            v-if="canManage && row.status !== 'RETIRED'"
            link
            type="danger"
            :data-test="`retire-${row.id}`"
            @click="retire(row)"
          >
            停用
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <QuizQuestionImportDialog v-model="importVisible" @imported="load" />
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

.page__filter {
  margin-bottom: 16px;
}
</style>
