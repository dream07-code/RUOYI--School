<script setup>
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { collectPointEntries } from "@/api/kechuang/modules/points";
import { listMembers } from "@/api/kechuang/modules/members";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { formatDateTime } from "@/utils/kechuang/datetime";
import { useRouter } from "vue-router";
import { requireRoles } from "@/utils/kechuang/roleGuard";
const auth = useAuthStore();
const data = ref(null);
const members = ref([]);
const memberNames = ref(/* @__PURE__ */ new Map());
const loading = ref(false);
const loadingMembers = ref(false);
const page = ref(1);
const size = ref(20);
const month = ref("");
const ledgerMemberIds = computed(
  () => [...new Set([auth.user?.memberId, ...members.value.map((member) => member.id)].filter((id) => Boolean(id)))]
);
const SOURCE_LABELS = {
  SUBMISSION_BASE: "\u63D0\u4EA4\u4FDD\u5E95",
  AI_ADJUSTMENT: "\u8BC4\u5206\u8C03\u6574",
  MANUAL_ADJUSTMENT: "\u4EBA\u5DE5\u8C03\u6574",
  REVERSAL: "\u51B2\u6B63"
};
async function loadMembers() {
  loadingMembers.value = true;
  try {
    const collected = [];
    let currentPage = 1;
    let total = 0;
    do {
      const result = await listMembers({ page: currentPage, size: 200 });
      collected.push(...result.items);
      total = result.total;
      currentPage += 1;
    } while (collected.length < total);
    members.value = collected;
    memberNames.value = new Map(collected.map((member) => [member.id, member.name]));
    if (auth.user?.memberId) {
      memberNames.value.set(auth.user.memberId, auth.user.displayName);
    }
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loadingMembers.value = false;
  }
}
async function loadLedger() {
  loading.value = true;
  try {
    data.value = await collectPointEntries(
      ledgerMemberIds.value,
      { month: month.value || void 0 },
      page.value,
      size.value
    );
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function memberLabel(memberId) {
  const name = memberNames.value.get(memberId);
  return name ? `${memberId} \xB7 ${name}` : memberId;
}
function onPageChange(next) {
  page.value = next;
  void loadLedger();
}
function onMonthChange() {
  page.value = 1;
  void loadLedger();
}
const router = useRouter();
onMounted(async () => {
  if (!(await requireRoles(["COLLEGE_ADMIN", "DIRECTION_LEADER"], router, "该功能仅管理员 / 负责人可用"))) return;
  await loadMembers();
  await loadLedger();
});
</script>

<template>
  <el-card v-loading="loading || loadingMembers" shadow="never">
    <template #header>
      <div class="page__header">
        <span>积分流水</span>
        <el-date-picker
          v-model="month"
          type="month"
          format="YYYY-MM"
          value-format="YYYY-MM"
          placeholder="全部月份"
          clearable
          @change="onMonthChange"
        />
      </div>
    </template>

    <el-alert type="info" :closable="false" show-icon class="page__notice">
      按当前权限范围汇总成员流水；积分只读，页面不会修改积分或触发淘汰。
    </el-alert>

    <el-table v-loading="loading" :data="data?.items ?? []" row-key="id">
      <el-table-column label="记录时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.recordedAt) }}</template>
      </el-table-column>
      <el-table-column label="成员" width="150">
        <template #default="{ row }">{{ memberLabel(row.memberId) }}</template>
      </el-table-column>
      <el-table-column prop="delta" label="变动" width="80">
        <template #default="{ row }">
          <span :class="row.delta >= 0 ? 'points__positive' : 'points__negative'">
            {{ row.delta >= 0 ? `+${row.delta}` : row.delta }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="来源" width="110">
        <template #default="{ row }">{{ SOURCE_LABELS[row.source] ?? row.source }}</template>
      </el-table-column>
      <el-table-column label="关联报告" width="180">
        <template #default="{ row }">{{ row.reportType }} · {{ row.reportId }} · v{{ row.reportVersion }}</template>
      </el-table-column>
      <el-table-column label="生效时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.effectiveAt) }}</template>
      </el-table-column>
      <el-table-column prop="ruleVersion" label="规则版本" width="120" />
      <el-table-column prop="reason" label="说明" min-width="220" show-overflow-tooltip />
    </el-table>

    <div class="page__pagination">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="data?.total ?? 0"
        :current-page="page"
        :page-size="size"
        @current-change="onPageChange"
      />
    </div>
  </el-card>
</template>

<style scoped>
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page__notice {
  margin-bottom: 16px;
}

.page__pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.points__positive {
  color: var(--el-color-success);
  font-weight: 600;
}

.points__negative {
  color: var(--el-color-danger);
  font-weight: 600;
}
</style>
