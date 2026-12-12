<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useRouter } from "vue-router";
import { requireRoles } from "@/utils/kechuang/roleGuard";
import { appointLeader, listLeaders, revokeLeader, updateLeader } from "@/api/kechuang/modules/leaders";
import { listMembers } from "@/api/kechuang/modules/members";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
const directions = useDirectionsStore();
const data = ref(null);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
const appointVisible = ref(false);
const appointSubmitting = ref(false);
const lookingUp = ref(false);
const appointTarget = ref(null);
const lookupError = ref("");
const appointForm = reactive({
  studentNo: "",
  managedDirectionIds: [],
  reason: ""
});
function openAppoint() {
  appointForm.studentNo = "";
  appointForm.managedDirectionIds = [];
  appointForm.reason = "";
  appointTarget.value = null;
  lookupError.value = "";
  appointVisible.value = true;
}
async function lookupByStudentNo() {
  const studentNo = appointForm.studentNo.trim();
  appointTarget.value = null;
  lookupError.value = "";
  if (!studentNo) return null;
  lookingUp.value = true;
  try {
    const result = await listMembers({ keyword: studentNo, size: 20 });
    const matched = result.items.find((item) => item.studentNo === studentNo);
    if (!matched) {
      lookupError.value = `\u672A\u627E\u5230\u5B66\u53F7\u4E3A ${studentNo} \u7684\u6210\u5458\uFF0C\u8BF7\u786E\u8BA4\u5B66\u53F7\u6216\u5148\u5728\u4EBA\u5458\u7BA1\u7406\u4E2D\u521B\u5EFA`;
      return null;
    }
    if (matched.membershipStatus !== "ACTIVE") {
      lookupError.value = `${matched.name}\uFF08${studentNo}\uFF09\u4E0D\u662F\u5728\u7C4D\u6210\u5458\uFF0C\u4E0D\u80FD\u4EFB\u547D`;
      return null;
    }
    appointTarget.value = matched;
    return matched;
  } catch (error) {
    lookupError.value = describeError(toApiError(error));
    return null;
  } finally {
    lookingUp.value = false;
  }
}
function onStudentNoInput() {
  appointTarget.value = null;
  lookupError.value = "";
}
async function submitAppoint() {
  if (!appointForm.managedDirectionIds.length) {
    ElMessage.warning("\u8BF7\u81F3\u5C11\u9009\u62E9\u4E00\u4E2A\u7BA1\u8F96\u65B9\u5411");
    return;
  }
  if (appointForm.reason.trim().length < 5) {
    ElMessage.warning("\u4EFB\u547D\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26");
    return;
  }
  appointSubmitting.value = true;
  try {
    const target = appointTarget.value ?? await lookupByStudentNo();
    if (!target) return;
    const payload = {
      memberId: target.id,
      version: target.version,
      managedDirectionIds: appointForm.managedDirectionIds,
      reason: appointForm.reason.trim()
    };
    await appointLeader(payload, newIdempotencyKey());
    ElMessage.success(`\u5DF2\u4EFB\u547D ${target.name} \u4E3A\u65B9\u5411\u8D1F\u8D23\u4EBA`);
    appointVisible.value = false;
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    appointSubmitting.value = false;
  }
}
async function load() {
  loading.value = true;
  try {
    data.value = await listLeaders({ page: page.value, size: size.value });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
const updateVisible = ref(false);
const updateSubmitting = ref(false);
const updateTarget = ref(null);
const updateForm = reactive({
  managedDirectionIds: [],
  reason: ""
});
const currentDirectionNames = computed(() => {
  const ids = updateTarget.value?.managedDirectionIds ?? [];
  if (!ids.length) return "\u6682\u65E0";
  return ids.map((id) => directions.nameOf(id)).join("\u3001");
});
function openUpdate(row) {
  updateTarget.value = row;
  updateForm.managedDirectionIds = [...row.managedDirectionIds];
  updateForm.reason = "";
  updateVisible.value = true;
}
async function submitUpdate() {
  const target = updateTarget.value;
  if (!target) return;
  if (!updateForm.managedDirectionIds.length) {
    ElMessage.warning("\u8BF7\u81F3\u5C11\u9009\u62E9\u4E00\u4E2A\u7BA1\u8F96\u65B9\u5411");
    return;
  }
  if (updateForm.reason.trim().length < 5) {
    ElMessage.warning("\u8C03\u6574\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26");
    return;
  }
  updateSubmitting.value = true;
  try {
    const payload = {
      version: target.version,
      reason: updateForm.reason.trim(),
      managedDirectionIds: [...updateForm.managedDirectionIds]
    };
    await updateLeader(target.id, payload);
    ElMessage.success("\u5DF2\u8C03\u6574");
    updateVisible.value = false;
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    updateSubmitting.value = false;
  }
}
async function handleRevoke(row) {
  const { value: reason } = await ElMessageBox.prompt(`\u8BF7\u8F93\u5165\u64A4\u9500 ${row.name} \u8D1F\u8D23\u4EBA\u8EAB\u4EFD\u7684\u539F\u56E0\uFF08\u81F3\u5C11 5 \u4E2A\u5B57\u7B26\uFF09`, "\u64A4\u9500\u8D1F\u8D23\u4EBA", {
    confirmButtonText: "\u786E\u8BA4\u64A4\u9500",
    cancelButtonText: "\u53D6\u6D88",
    inputValidator: (v) => v && v.trim().length >= 5 ? true : "\u539F\u56E0\u81F3\u5C11 5 \u4E2A\u5B57\u7B26"
  }).catch(() => ({ value: null }));
  if (!reason) return;
  try {
    await revokeLeader(row.id, { version: row.version, reason }, newIdempotencyKey());
    ElMessage.success("\u5DF2\u64A4\u9500");
    await load();
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  }
}
const router = useRouter();
onMounted(async () => {
  if (!(await requireRoles(["COLLEGE_ADMIN"], router, "该功能仅学院管理员可用"))) return;
  await directions.ensureLoaded();
  await load();
});
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="page__header">
        <span>负责人管理</span>
        <el-button type="primary" @click="openAppoint">任命负责人</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="data?.items ?? []" row-key="id">
      <el-table-column prop="studentNo" label="学号" width="140" />
      <el-table-column prop="name" label="姓名" width="100" />
      <el-table-column label="所属方向" width="120">
        <template #default="{ row }">{{ directions.nameOf(row.directionId) }}</template>
      </el-table-column>
      <el-table-column label="管辖方向" min-width="200">
        <template #default="{ row }">
          {{ row.managedDirectionIds.map((id: string) => directions.nameOf(id)).join('、') }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openUpdate(row)">调整管辖</el-button>
          <el-button link type="danger" @click="handleRevoke(row)">撤销</el-button>
        </template>
      </el-table-column>
    </el-table>


    <el-dialog v-model="appointVisible" title="任命负责人" width="520px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="学号" required>
          <el-input
            v-model="appointForm.studentNo"
            placeholder="输入学号，失焦后自动查找成员"
            clearable
            @input="onStudentNoInput"
            @blur="lookupByStudentNo"
            @keyup.enter="lookupByStudentNo"
          />
          <div v-if="lookingUp" class="appoint-hint">查找中…</div>
          <div v-else-if="lookupError" class="appoint-hint appoint-hint--error">
            {{ lookupError }}
          </div>
          <div v-else-if="appointTarget" class="appoint-hint">
            已找到：{{ appointTarget.name }} · {{ directions.nameOf(appointTarget.directionId) }}
          </div>
        </el-form-item>
        <el-form-item label="管辖方向" required>
          <el-select
            v-model="appointForm.managedDirectionIds"
            multiple
            placeholder="可多选"
            style="width: 100%"
          >
            <el-option v-for="d in directions.items" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任命原因" required>
          <el-input
            v-model="appointForm.reason"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="至少 5 个字符"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appointVisible = false">取消</el-button>
        <el-button type="primary" :loading="appointSubmitting" @click="submitAppoint">
          确认任命
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="updateVisible" title="调整管辖方向" width="520px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="负责人">
          <span>{{ updateTarget?.name }}（{{ updateTarget?.studentNo }}）</span>
        </el-form-item>
        <el-form-item label="当前方向">
          <span>{{ currentDirectionNames }}</span>
        </el-form-item>
        <el-form-item label="管辖方向" required>
          <el-select
            v-model="updateForm.managedDirectionIds"
            data-test="managed-directions"
            multiple
            placeholder="请选择管辖方向（可多选）"
            style="width: 100%"
          >
            <el-option v-for="d in directions.items" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
          <div v-if="!updateForm.managedDirectionIds.length" class="appoint-hint appoint-hint--error">
            至少选择一个方向，清空后不能提交
          </div>
        </el-form-item>
        <el-form-item label="调整原因" required>
          <el-input
            v-model="updateForm.reason"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="至少 5 个字符"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="updateVisible = false">取消</el-button>
        <el-button
          type="primary"
          data-test="confirm-update"
          :loading="updateSubmitting"
          :disabled="!updateForm.managedDirectionIds.length"
          @click="submitUpdate"
        >
          确认调整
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

.appoint-hint {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.4;
}

.appoint-hint--error {
  color: var(--el-color-danger);
}
</style>
