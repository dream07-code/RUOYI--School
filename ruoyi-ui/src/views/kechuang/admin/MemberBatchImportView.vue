<script setup>
import { computed, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import * as XLSX from "xlsx";
import { createMember } from "@/api/kechuang/modules/members";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { newIdempotencyKey } from "@/api/kechuang/idempotency";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
const router = useRouter();
const directions = useDirectionsStore();
const fileInput = ref();
const fileName = ref("");
const previewRows = ref([]);
const importing = ref(false);
const imported = ref(false);
const HEADERS = ["\u5B66\u53F7", "\u59D3\u540D", "\u65B9\u5411", "\u4E13\u4E1A", "\u73ED\u7EA7", "\u5E74\u7EA7", "\u8054\u7CFB\u65B9\u5F0F"];
const byName = computed(() => {
  const map = /* @__PURE__ */ new Map();
  for (const d of directions.items) {
    map.set(d.name.trim().toLowerCase(), d.id);
    map.set(d.code.trim().toLowerCase(), d.id);
  }
  return map;
});
const stats = computed(() => {
  const rows = previewRows.value;
  return {
    total: rows.length,
    ok: rows.filter((r) => r.status === "ok").length,
    fail: rows.filter((r) => r.status === "fail").length,
    pending: rows.filter((r) => r.status === "pending").length
  };
});
function pickFile() {
  fileInput.value?.click();
}
async function onFileChange(e) {
  const input = e.target;
  const file = input.files?.[0];
  if (!file) return;
  input.value = "";
  try {
    await directions.ensureLoaded();
  } catch {
    ElMessage.error("\u65B9\u5411\u76EE\u5F55\u52A0\u8F7D\u5931\u8D25\uFF0C\u65E0\u6CD5\u89E3\u6790\u300C\u65B9\u5411\u300D\u5217\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5");
    return;
  }
  try {
    const buf = await file.arrayBuffer();
    const wb = XLSX.read(buf, { type: "array" });
    const sheet = wb.Sheets[wb.SheetNames[0]];
    if (!sheet) {
      ElMessage.error("Excel \u91CC\u6CA1\u6709\u627E\u5230\u5DE5\u4F5C\u8868");
      return;
    }
    const matrix = XLSX.utils.sheet_to_json(sheet, { header: 1, raw: false, defval: "" });
    const rows = parseMatrix(matrix);
    if (rows.length === 0) {
      previewRows.value = [];
      ElMessage.warning("\u6CA1\u6709\u89E3\u6790\u5230\u4EFB\u4F55\u6570\u636E\u884C\uFF0C\u8BF7\u786E\u8BA4\u8868\u683C\u7ED3\u6784");
      return;
    }
    fileName.value = file.name;
    previewRows.value = rows;
    imported.value = false;
    ElMessage.success(`\u5DF2\u89E3\u6790 ${rows.length} \u884C\uFF0C\u8BF7\u6838\u5BF9\u540E\u70B9\u51FB\u5BFC\u5165`);
  } catch {
    ElMessage.error("\u6587\u4EF6\u89E3\u6790\u5931\u8D25\uFF0C\u8BF7\u786E\u8BA4\u662F\u6709\u6548\u7684 .xlsx \u6587\u4EF6");
  }
}
function parseMatrix(matrix) {
  if (matrix.length === 0) return [];
  const first = matrix[0].map((c) => String(c ?? "").trim());
  const startIndex = first.includes("\u5B66\u53F7") ? 1 : 0;
  const out = [];
  for (let i = startIndex; i < matrix.length; i++) {
    const cells = matrix[i].map((c) => String(c ?? "").trim());
    const [studentNo = "", name = "", directionName = "", major = "", className = "", gradeRaw = "", contact = ""] = cells;
    if (![studentNo, name, directionName, major, className, gradeRaw, contact].some((v) => v !== "")) {
      continue;
    }
    const grade = gradeRaw === "" ? null : Number(gradeRaw);
    out.push({
      line: i + 1,
      studentNo,
      name,
      directionName,
      directionId: byName.value.get(directionName.toLowerCase()) ?? null,
      major,
      className,
      grade: grade !== null && Number.isFinite(grade) ? grade : null,
      contact,
      key: newIdempotencyKey(),
      status: "pending",
      message: ""
    });
  }
  return out;
}
function validateRow(r) {
  if (!r.studentNo) return "\u5B66\u53F7\u4E0D\u80FD\u4E3A\u7A7A";
  if (r.studentNo.length > 32) return "\u5B66\u53F7\u4E0D\u80FD\u8D85\u8FC7 32 \u4E2A\u5B57\u7B26";
  if (!/^[A-Za-z0-9_-]+$/.test(r.studentNo)) return "\u5B66\u53F7\u53EA\u80FD\u5305\u542B\u5B57\u6BCD\u3001\u6570\u5B57\u3001\u4E0B\u5212\u7EBF\u548C\u8FDE\u5B57\u7B26";
  if (!r.name) return "\u59D3\u540D\u4E0D\u80FD\u4E3A\u7A7A";
  if (r.name.length > 64) return "\u59D3\u540D\u4E0D\u80FD\u8D85\u8FC7 64 \u4E2A\u5B57\u7B26";
  if (!r.directionName) return "\u65B9\u5411\u4E0D\u80FD\u4E3A\u7A7A";
  if (!r.directionId) return `\u65B9\u5411\u300C${r.directionName}\u300D\u4E0D\u5B58\u5728\uFF0C\u5E94\u586B\u5199\u65B9\u5411\u540D\u79F0\u6216\u4EE3\u7801`;
  for (const [label, v] of [
    ["\u4E13\u4E1A", r.major],
    ["\u73ED\u7EA7", r.className],
    ["\u8054\u7CFB\u65B9\u5F0F", r.contact]
  ]) {
    if (v.length > 100) return `${label}\u4E0D\u80FD\u8D85\u8FC7 100 \u4E2A\u5B57\u7B26`;
  }
  if (r.grade !== null && (!Number.isInteger(r.grade) || r.grade < 1900 || r.grade > 2200)) {
    return "\u5E74\u7EA7\u9700\u4E3A 1900\u20132200 \u4E4B\u95F4\u7684\u6574\u6570";
  }
  return "";
}
async function startImport() {
  const rows = previewRows.value.filter((r) => r.status !== "ok");
  if (rows.length === 0) {
    ElMessage.warning("\u6CA1\u6709\u5F85\u5BFC\u5165\u7684\u6570\u636E");
    return;
  }
  importing.value = true;
  let okCount = 0;
  for (const r of rows) {
    const localError = validateRow(r);
    if (localError) {
      r.status = "fail";
      r.message = localError;
      continue;
    }
    const payload = {
      studentNo: r.studentNo,
      name: r.name,
      directionId: r.directionId,
      major: r.major || null,
      className: r.className || null,
      grade: r.grade,
      contact: r.contact || null
    };
    try {
      await createMember(payload, r.key);
      r.status = "ok";
      r.message = "\u5DF2\u521B\u5EFA";
      okCount++;
    } catch (error) {
      r.status = "fail";
      r.message = describeError(toApiError(error));
    }
  }
  importing.value = false;
  imported.value = true;
  if (stats.value.fail === 0) {
    ElMessage.success(`\u5168\u90E8 ${okCount} \u540D\u5B66\u751F\u5BFC\u5165\u6210\u529F`);
  } else {
    ElMessage.warning(`\u6210\u529F ${okCount} \u540D\uFF0C\u5931\u8D25 ${stats.value.fail} \u540D\uFF0C\u89C1\u4E0B\u8868`);
  }
}
function downloadTemplate() {
  const header = [...HEADERS];
  const example = ["MOCK20260001", "\u793A\u4F8B\u540C\u5B66", "AI \u5168\u6808", "\u8F6F\u4EF6\u5DE5\u7A0B", "\u8BA1\u79D1 1 \u73ED", 2026, "13800000000"];
  const ws = XLSX.utils.aoa_to_sheet([header, example]);
  ws["!cols"] = [{ wch: 16 }, { wch: 10 }, { wch: 16 }, { wch: 14 }, { wch: 12 }, { wch: 8 }, { wch: 16 }];
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, ws, "\u5B66\u751F\u5BFC\u5165");
  XLSX.writeFile(wb, "\u5B66\u751F\u6279\u91CF\u5BFC\u5165\u6A21\u677F.xlsx");
}
function cancel() {
  void router.push({ name: "admin-members" });
}
</script>

<template>
  <el-card shadow="never">
    <template #header>批量导入学生</template>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="支持 .xlsx。方向一列填写方向名称（如 AI 全栈）或代码（如 AI_FULLSTACK）。学号需唯一，重复的行会失败但不影响其他行。初始密码为统一初始口令。"
      class="import__tip"
    />

    <div class="import__toolbar">
      <el-button type="primary" :disabled="importing" @click="pickFile">选择 Excel 文件</el-button>
      <el-button :disabled="importing" @click="downloadTemplate">下载模板</el-button>
      <el-button
        v-if="previewRows.length > 0"
        type="success"
        :loading="importing"
        @click="startImport"
      >
        开始导入{{ stats.pending > 0 || stats.fail > 0 ? `（待处理 ${stats.pending + stats.fail} 行）` : '' }}
      </el-button>
      <el-button @click="cancel">返回列表</el-button>
      <span v-if="fileName" class="import__file">{{ fileName }}</span>
    </div>

    <input
      ref="fileInput"
      type="file"
      accept=".xlsx"
      class="import__hidden"
      @change="onFileChange"
    />

    <el-alert
      v-if="imported && stats.ok > 0"
      type="success"
      :closable="false"
      show-icon
      :title="`本次成功导入 ${stats.ok} 名学生`"
      class="import__tip"
    />

    <el-table v-if="previewRows.length > 0" :data="previewRows" class="import__table">
      <el-table-column prop="line" label="行号" width="70" />
      <el-table-column prop="studentNo" label="学号" min-width="130" />
      <el-table-column prop="name" label="姓名" min-width="90" />
      <el-table-column prop="directionName" label="方向" min-width="130" />
      <el-table-column prop="major" label="专业" min-width="110" />
      <el-table-column prop="className" label="班级" min-width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="contact" label="联系方式" min-width="130" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag v-if="row.status === 'ok'" type="success" size="small">成功</el-tag>
          <el-tag v-else-if="row.status === 'fail'" type="danger" size="small">失败</el-tag>
          <el-tag v-else type="info" size="small">待导入</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="说明" min-width="180" />
    </el-table>
  </el-card>
</template>

<style scoped>
.import__tip {
  margin-bottom: 1rem;
}

.import__toolbar {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
  margin-bottom: 1rem;
}

.import__file {
  color: var(--el-text-color-secondary);
  font-size: 0.875rem;
}

.import__hidden {
  display: none;
}

.import__table {
  width: 100%;
}
</style>
