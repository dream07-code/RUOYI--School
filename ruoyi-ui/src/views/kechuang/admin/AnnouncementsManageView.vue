<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  createAnnouncement,
  listAnnouncements,
  withdrawAnnouncement
} from "@/api/kechuang/modules/announcements";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { formatDateTime } from "@/utils/kechuang/datetime";
const auth = useAuthStore();
const directions = useDirectionsStore();
const items = ref([]);
const loading = ref(false);
const submitting = ref(false);
const formRef = ref();
const form = reactive({ title: "", content: "", directionId: "" });
const rules = {
  title: [{ required: true, message: "\u8BF7\u8F93\u5165\u6807\u9898", trigger: "blur", max: 120 }],
  content: [{ required: true, message: "\u8BF7\u8F93\u5165\u5185\u5BB9", trigger: "blur", max: 2e3 }]
};
const isAdmin = computed(() => auth.isAdmin);
const directionOptions = computed(
  () => isAdmin.value ? directions.items.map((item) => ({ value: item.id, label: item.name })) : (auth.user?.managedDirectionIds ?? []).map((id) => directions.items.find((item) => item.id === id)).filter((item) => item !== void 0).map((item) => ({ value: item.id, label: item.name }))
);
function scopeLabel(row) {
  return row.scope === "COLLEGE" ? "\u5B66\u9662\u7EA7" : row.directionName ?? "\u65B9\u5411\u7EA7";
}
// 撤回权限与后端 requireWithdrawRole 对齐：
// 管理员可撤任意公告；负责人只能撤「所辖方向 + 本人发布」的公告。
function canWithdraw(row) {
  if (isAdmin.value) return true;
  if (!auth.isLeader) return false;
  const self = row.createdBy != null && String(row.createdBy) === String(auth.user?.userId);
  const inScope = row.scope === "DIRECTION" && auth.managedDirectionIds.includes(String(row.directionId));
  return self && inScope;
}
async function load() {
  loading.value = true;
  try {
    items.value = (await listAnnouncements()).items;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function publish() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
  try {
    await createAnnouncement(
      {
        title: form.title.trim(),
        content: form.content.trim(),
        ...form.directionId ? { directionId: form.directionId } : {}
      },
      newIdempotencyKey()
    );
    ElMessage.success("\u516C\u544A\u5DF2\u53D1\u5E03");
    form.title = "";
    form.content = "";
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    submitting.value = false;
  }
}
async function withdraw(row) {
  const confirmed = await ElMessageBox.confirm(
    "\u64A4\u56DE\u540E\u6240\u6709\u6210\u5458\u5C06\u4E0D\u518D\u770B\u5230\u8BE5\u516C\u544A\uFF0C\u64CD\u4F5C\u4E0D\u53EF\u64A4\u9500\u3002",
    "\u786E\u8BA4\u64A4\u56DE\u516C\u544A\uFF1F",
    { type: "warning", confirmButtonText: "\u786E\u8BA4\u64A4\u56DE", cancelButtonText: "\u53D6\u6D88" }
  ).then(() => true).catch(() => false);
  if (!confirmed) return;
  try {
    await withdrawAnnouncement(row.id, newIdempotencyKey());
    ElMessage.success("\u516C\u544A\u5DF2\u64A4\u56DE");
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
onMounted(async () => {
  await directions.ensureLoaded().catch(() => void 0);
  if (!isAdmin.value && directionOptions.value.length > 0) {
    form.directionId = directionOptions.value[0].value;
  }
  await load();
});
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <span>公告管理</span>
    </template>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="announcement-form"
      data-test="announcement-form"
    >
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" maxlength="120" show-word-limit data-test="announcement-title" />
      </el-form-item>
      <el-form-item label="内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          maxlength="2000"
          show-word-limit
          data-test="announcement-content"
        />
      </el-form-item>
      <el-form-item :label="isAdmin ? '作用范围' : '发布方向'">
        <el-select
          v-if="directionOptions.length > 1 || isAdmin"
          v-model="form.directionId"
          data-test="announcement-scope"
          style="width: 240px"
        >
          <el-option v-if="isAdmin" label="学院级（全体可见）" value="" />
          <el-option
            v-for="option in directionOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
        <el-tag v-else type="info" effect="plain">{{ directionOptions[0]?.label ?? '所辖方向' }}</el-tag>
      </el-form-item>
      <el-button
        type="primary"
        :loading="submitting"
        data-test="publish-announcement"
        @click="publish"
      >
        发布公告
      </el-button>
    </el-form>

    <el-table v-loading="loading" :data="items" row-key="id" class="announcement-table">
      <el-table-column label="标题" min-width="180">
        <template #default="{ row }">{{ row.title }}</template>
      </el-table-column>
      <el-table-column label="内容" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">{{ row.content }}</template>
      </el-table-column>
      <el-table-column label="范围" width="140">
        <template #default="{ row }">
          <el-tag :type="row.scope === 'COLLEGE' ? 'warning' : 'primary'" effect="plain">
            {{ scopeLabel(row) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发布时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="canWithdraw(row)"
            link
            type="danger"
            :data-test="`withdraw-${row.id}`"
            @click="withdraw(row)"
          >
            撤回
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<style scoped>
.announcement-form {
  max-width: 640px;
  margin-bottom: 16px;
}

.announcement-table {
  margin-top: 8px;
}
</style>
