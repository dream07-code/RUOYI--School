<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  addMemberPoints,
  correctStudentNumber,
  deleteMember,
  getMember,
  resetMemberPassword,
  resetMemberPoints,
  restoreMember,
  updateMember
} from "@/api/kechuang/modules/members";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const directions = useDirectionsStore();
const memberId = computed(() => route.params.memberId);
const member = ref(null);
const loading = ref(false);
const saving = ref(false);
const formRef = ref();
const form = reactive({
  name: "",
  major: "",
  className: "",
  grade: null,
  contact: "",
  directionId: ""
});
const rules = {
  name: [{ required: true, message: "\u8BF7\u8F93\u5165\u59D3\u540D", trigger: "blur" }]
};
const isAdmin = computed(() => auth.isAdmin);
const isLeader = computed(() => auth.isLeader);
const canEdit = computed(() => isAdmin.value || isLeader.value);
const canRestore = computed(() => isAdmin.value && member.value?.membershipStatus === "REMOVED");
const canAddPoints = computed(() => isAdmin.value && member.value?.membershipStatus === "ACTIVE");
const canResetPoints = computed(() => isAdmin.value && member.value?.membershipStatus === "ACTIVE");
const canResetPassword = computed(() => isAdmin.value && member.value?.accountStatus === "ENABLED");
const canCorrectNo = computed(() => isAdmin.value);
const canDelete = computed(() => isAdmin.value && member.value?.role === "STUDENT");
async function load() {
  loading.value = true;
  try {
    const m = await getMember(memberId.value);
    member.value = m;
    form.name = m.name;
    form.major = m.major ?? "";
    form.className = m.className ?? "";
    form.grade = m.grade;
    form.contact = m.contact ?? "";
    form.directionId = m.directionId;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    const payload = {
      version: member.value.version,
      name: form.name,
      major: form.major || null,
      className: form.className || null,
      grade: form.grade,
      contact: form.contact || null
    };
    if (isAdmin.value) {
      payload.directionId = form.directionId;
    }
    const updated = await updateMember(memberId.value, payload);
    member.value = updated;
    ElMessage.success("\u5DF2\u4FDD\u5B58");
  } catch (error) {
    const apiError = toApiError(error);
    if (apiError.isVersionConflict) {
      await load();
      ElMessage.warning("\u6210\u5458\u4FE1\u606F\u5DF2\u88AB\u4ED6\u4EBA\u4FEE\u6539\uFF0C\u5DF2\u4E3A\u4F60\u5237\u65B0\uFF0C\u8BF7\u786E\u8BA4\u540E\u518D\u63D0\u4EA4");
    } else {
      ElMessage.error(describeError(apiError));
    }
  } finally {
    saving.value = false;
  }
}
async function handleRestore() {
  const { value: reason } = await ElMessageBox.prompt("\u8BF7\u8F93\u5165\u6062\u590D\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09", "\u6062\u590D\u5B66\u751F", {
    confirmButtonText: "\u786E\u8BA4\u6062\u590D",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
  }).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    const updated = await restoreMember(
      memberId.value,
      { version: member.value.version, reason },
      newIdempotencyKey()
    );
    member.value = updated;
    ElMessage.success("\u5DF2\u6062\u590D\uFF0C\u51C0\u79EF\u5206\u5DF2\u6E05\u96F6\uFF0C\u5F00\u59CB\u65B0\u7684 14 \u5929\u89C2\u5BDF\u671F");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
async function handleAddPoints() {
  const { value: points } = await ElMessageBox.prompt("\u8BF7\u8F93\u5165\u8981\u589E\u52A0\u7684\u79EF\u5206\uFF08\u6B63\u6574\u6570\uFF09", "\u7BA1\u7406\u5458\u52A0\u5206", {
    confirmButtonText: "\u786E\u8BA4\u52A0\u5206",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => {
      const n = Number(v);
      return Number.isInteger(n) && n > 0 ? true : "\u8BF7\u8F93\u5165\u6B63\u6574\u6570";
    }
  }).catch(() => ({ value: null }));
  if (!points) return;
  try {
    const updated = await addMemberPoints(memberId.value, { points: Number(points) });
    member.value = updated;
    ElMessage.success(`\u5DF2\u52A0 ${points} \u5206`);
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
async function handleResetPassword() {
  const { value: reason } = await ElMessageBox.prompt("\u8BF7\u8F93\u5165\u91CD\u7F6E\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09", "\u91CD\u7F6E\u5BC6\u7801", {
    confirmButtonText: "\u786E\u8BA4\u91CD\u7F6E",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
  }).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    const updated = await resetMemberPassword(
      memberId.value,
      { version: member.value.version, reason },
      newIdempotencyKey()
    );
    member.value = updated;
    ElMessage.success("\u5BC6\u7801\u5DF2\u91CD\u7F6E\u4E3A\u7EDF\u4E00\u521D\u59CB\u53E3\u4EE4\uFF0C\u8BE5\u6210\u5458\u9700\u91CD\u65B0\u767B\u5F55\u5E76\u4FEE\u6539\u5BC6\u7801");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
async function handleCorrectNo() {
  const { value: newStudentNo } = await ElMessageBox.prompt("\u8BF7\u8F93\u5165\u65B0\u7684\u5B66\u53F7", "\u66F4\u6B63\u5B66\u53F7", {
    confirmButtonText: "\u786E\u8BA4\u66F4\u6B63",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => v && v.trim().length > 0 ? true : "\u8BF7\u8F93\u5165\u5B66\u53F7"
  }).catch(() => ({ value: null }));
  if (!newStudentNo) return;
  const { value: reason } = await ElMessageBox.prompt("\u8BF7\u8F93\u5165\u66F4\u6B63\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09", "\u66F4\u6B63\u5B66\u53F7", {
    confirmButtonText: "\u786E\u8BA4",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
  }).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    const updated = await correctStudentNumber(
      memberId.value,
      { version: member.value.version, newStudentNo, reason },
      newIdempotencyKey()
    );
    member.value = updated;
    ElMessage.success("\u5B66\u53F7\u5DF2\u66F4\u6B63\uFF0C\u8BE5\u6210\u5458\u7684\u5168\u90E8\u4F1A\u8BDD\u5DF2\u5931\u6548");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
async function handleResetPoints() {
  const { value: reason } = await ElMessageBox.prompt(
    "\u51C0\u79EF\u5206\u5C06\u6E05\u96F6\uFF08\u5386\u53F2\u6D41\u6C34\u4FDD\u7559\uFF0C\u53EF\u5BA1\u8BA1\uFF09\uFF0C\u6392\u884C\u540C\u6B65\u66F4\u65B0\u3002\u8BF7\u8F93\u5165\u91CD\u7F6E\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09",
    "\u91CD\u7F6E\u79EF\u5206",
    {
      confirmButtonText: "\u786E\u8BA4\u91CD\u7F6E",
      cancelButtonText: "\u53D6\u6D88",
      inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
    }
  ).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    const updated = await resetMemberPoints(
      memberId.value,
      { version: member.value.version, reason },
      newIdempotencyKey()
    );
    member.value = updated;
    ElMessage.success("\u51C0\u79EF\u5206\u5DF2\u6E05\u96F6\uFF0C\u5386\u53F2\u6D41\u6C34\u4FDD\u7559");
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
async function handleDelete() {
  const { value: reason } = await ElMessageBox.prompt(
    "\u5C06\u6C38\u4E45\u5220\u9664\u8BE5\u5B66\u751F\u53CA\u5176\u767B\u5F55\u8D26\u53F7\uFF0C\u65E0\u6CD5\u6062\u590D\uFF1B\u5DF2\u6709\u65E5\u62A5/\u79EF\u5206/\u8003\u6838\u8BB0\u5F55\u7684\u5B66\u751F\u65E0\u6CD5\u5220\u9664\u3002\u8BF7\u8F93\u5165\u5220\u9664\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09",
    "\u5220\u9664\u5B66\u751F",
    {
      type: "warning",
      confirmButtonText: "\u786E\u8BA4\u5220\u9664",
      cancelButtonText: "\u53D6\u6D88",
      inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
    }
  ).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    await deleteMember(
      memberId.value,
      { version: member.value.version, reason },
      newIdempotencyKey()
    );
    ElMessage.success("\u5B66\u751F\u5DF2\u5220\u9664");
    void router.push({ name: "admin-members" });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
onMounted(async () => {
  await directions.ensureLoaded();
  await load();
});
</script>

<template>
  <div v-loading="loading">
    <el-card v-if="member" shadow="never">
      <template #header>
        <div class="detail__header">
          <span>{{ member.name }} · {{ member.studentNo }}</span>
          <div class="detail__tags">
            <el-tag v-if="member.role === 'DIRECTION_LEADER'" type="warning" effect="plain">负责人</el-tag>
            <el-tag v-if="member.membershipStatus === 'REMOVED'" type="danger" effect="plain">已移出</el-tag>
            <el-tag v-else-if="member.accountStatus === 'DISABLED'" type="info" effect="plain">已停用</el-tag>
            <el-tag v-else type="success" effect="plain">在册</el-tag>
          </div>
        </div>
      </template>

      <!-- 已移出信息 -->
      <el-alert
        v-if="member.membershipStatus === 'REMOVED'"
        type="error"
        :closable="false"
        show-icon
        :title="`移出时间：${member.removedAt ?? '—'}`"
        :description="member.removalReason ?? ''"
        class="detail__alert"
      />

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" :disabled="!canEdit" />
        </el-form-item>

        <el-form-item label="方向">
          <el-select v-model="form.directionId" :disabled="!isAdmin" style="width: 100%">
            <el-option v-for="d in directions.items" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
          <div class="detail__tip">只有学院管理员可以调整方向。</div>
        </el-form-item>

        <el-form-item label="专业">
          <el-input v-model="form.major" :disabled="!canEdit" />
        </el-form-item>

        <el-form-item label="班级">
          <el-input v-model="form.className" :disabled="!canEdit" />
        </el-form-item>

        <el-form-item label="年级">
          <el-input-number v-model="form.grade" :min="2020" :max="2030" :disabled="!canEdit" style="width: 100%" />
        </el-form-item>

        <el-form-item label="联系方式">
          <el-input v-model="form.contact" :disabled="!canEdit" />
        </el-form-item>

        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="累计积分">{{ member.totalPoints }}</el-descriptions-item>
          <el-descriptions-item label="加入时间">{{ member.joinedAt?.slice(0, 10) ?? '—' }}</el-descriptions-item>
          <el-descriptions-item label="版本号">{{ member.version }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail__actions">
          <el-button v-if="canEdit" type="primary" :loading="saving" @click="save">保存资料</el-button>
          <el-button v-if="canRestore" type="warning" @click="handleRestore">恢复学生</el-button>
          <el-button v-if="canAddPoints" type="success" @click="handleAddPoints">加分</el-button>
          <el-button v-if="canResetPoints" type="warning" plain @click="handleResetPoints">重置积分</el-button>
          <el-button v-if="canResetPassword" @click="handleResetPassword">重置密码</el-button>
          <el-button v-if="canCorrectNo" @click="handleCorrectNo">更正学号</el-button>
          <el-button v-if="canDelete" type="danger" plain data-test="delete-member" @click="handleDelete">删除学生</el-button>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.detail__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.detail__tags {
  display: flex;
  gap: 0.5rem;
}

.detail__alert {
  margin-bottom: 1rem;
}

.detail__tip {
  color: var(--el-text-color-secondary);
  font-size: 0.75rem;
}

.detail__actions {
  margin-top: 1rem;
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}
</style>
