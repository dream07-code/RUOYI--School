<script setup>
import { computed, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { createMember } from "@/api/kechuang/modules/members";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
const router = useRouter();
const directions = useDirectionsStore();
const auth = useAuthStore();
// 负责人只能在本辖区建学生：下拉仅列所辖方向
const directionOptions = computed(() =>
  auth.isAdmin
    ? directions.items
    : directions.items.filter((d) => auth.managedDirectionIds.includes(String(d.id)))
);
const formRef = ref();
const submitting = ref(false);
const form = reactive({
  studentNo: "",
  name: "",
  directionId: "",
  major: "",
  className: "",
  grade: null,
  contact: ""
});
const rules = {
  studentNo: [
    { required: true, message: "\u8BF7\u8F93\u5165\u5B66\u53F7", trigger: "blur" },
    { pattern: /^[A-Za-z0-9-]+$/, message: "\u5B66\u53F7\u53EA\u80FD\u5305\u542B\u5B57\u6BCD\u3001\u6570\u5B57\u548C\u8FDE\u5B57\u7B26", trigger: "blur" }
  ],
  name: [{ required: true, message: "\u8BF7\u8F93\u5165\u59D3\u540D", trigger: "blur" }],
  directionId: [{ required: true, message: "\u8BF7\u9009\u62E9\u65B9\u5411", trigger: "change" }]
};
async function submit() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
  try {
    const created = await createMember(
      {
        studentNo: form.studentNo,
        name: form.name,
        directionId: form.directionId,
        major: form.major || void 0,
        className: form.className || void 0,
        grade: form.grade ?? void 0,
        contact: form.contact || void 0
      },
      newIdempotencyKey()
    );
    ElMessage.success(`\u5B66\u751F ${created.name} \u5DF2\u521B\u5EFA\uFF0C\u521D\u59CB\u5BC6\u7801\u4E3A\u7EDF\u4E00\u521D\u59CB\u53E3\u4EE4`);
    await router.push({ name: "admin-member-detail", params: { memberId: created.id } });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    submitting.value = false;
  }
}
function cancel() {
  void router.push({ name: "admin-members" });
}
</script>

<template>
  <el-card shadow="never">
    <template #header>添加学生</template>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="学生只能由管理员或方向负责人添加，不提供注册入口。初始密码为统一初始口令，首次登录需修改。"
      class="create__tip"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="学号" prop="studentNo">
        <el-input v-model="form.studentNo" placeholder="例如 MOCK20260010" />
      </el-form-item>

      <el-form-item label="姓名" prop="name">
        <el-input v-model="form.name" />
      </el-form-item>

      <el-form-item label="方向" prop="directionId">
        <el-select v-model="form.directionId" style="width: 100%">
          <el-option v-for="d in directionOptions" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>
      </el-form-item>

      <el-form-item label="专业">
        <el-input v-model="form.major" />
      </el-form-item>

      <el-form-item label="班级">
        <el-input v-model="form.className" />
      </el-form-item>

      <el-form-item label="年级">
        <el-input-number v-model="form.grade" :min="2020" :max="2030" style="width: 100%" />
      </el-form-item>

      <el-form-item label="联系方式">
        <el-input v-model="form.contact" />
      </el-form-item>

      <div class="create__actions">
        <el-button type="primary" :loading="submitting" @click="submit">创建</el-button>
        <el-button @click="cancel">取消</el-button>
      </div>
    </el-form>
  </el-card>
</template>

<style scoped>
.create__tip {
  margin-bottom: 1rem;
}

.create__actions {
  margin-top: 1rem;
  display: flex;
  gap: 0.75rem;
}
</style>
