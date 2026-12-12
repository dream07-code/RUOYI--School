<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { requireRoles } from "@/utils/kechuang/roleGuard";
import { ElMessage } from "element-plus";
import { getMyPoints, listPointEntries } from "@/api/kechuang/modules/points";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { formatDateTime } from "@/utils/kechuang/datetime";
const summary = ref(null);
const entries = ref(null);
const loading = ref(false);
const month = ref("");
const page = ref(1);
const size = ref(20);
function currentMonth() {
  const d = new Date(Date.now() + 8 * 36e5);
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}`;
}
async function load() {
  loading.value = true;
  try {
    const [s, e] = await Promise.all([
      getMyPoints(month.value || void 0),
      listPointEntries({
        page: page.value,
        size: size.value,
        month: month.value || void 0
      })
    ]);
    summary.value = s;
    entries.value = e;
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function onPageChange(next) {
  page.value = next;
  void load();
}
function onMonthChange() {
  page.value = 1;
  void load();
}
const SOURCE_LABELS = {
  SUBMISSION_BASE: "\u63D0\u4EA4\u4FDD\u5E95",
  AI_ADJUSTMENT: "\u8BC4\u5206\u8C03\u6574",
  MANUAL_ADJUSTMENT: "\u4EBA\u5DE5\u8C03\u6574",
  REVERSAL: "\u51B2\u6B63"
};
const router = useRouter();
onMounted(async () => {
  // 管理员没有 memberId，后端 /points/me 会 403，这里直接引导到全量积分流水
  if (!(await requireRoles(["STUDENT", "DIRECTION_LEADER"], router, "「我的积分」仅学生 / 负责人可用，管理员请使用「积分流水」"))) {
    return;
  }
  month.value = currentMonth();
  void load();
});
</script>

<template>
  <div>
    <el-card shadow="never" class="points__summary">
      <template #header>积分总览</template>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-statistic title="累计积分" :value="summary?.totalPoints ?? 0" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="本月积分" :value="summary?.monthlyPoints ?? 0" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="结算月份" :value="summary?.month ?? '—'" />
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never" class="points__entries">
      <template #header>
        <div class="page__header">
          <span>积分流水</span>
          <el-date-picker
            v-model="month"
            type="month"
            format="YYYY-MM"
            value-format="YYYY-MM"
            placeholder="选择月份"
            @change="onMonthChange"
          />
        </div>
      </template>

      <el-table v-loading="loading" :data="entries?.items ?? []" row-key="id">
        <el-table-column label="时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.recordedAt) }}</template>
      </el-table-column>
        <el-table-column prop="delta" label="变动" width="80">
          <template #default="{ row }">
            <span :class="row.delta >= 0 ? 'points__positive' : 'points__negative'">
              {{ row.delta >= 0 ? `+${row.delta}` : row.delta }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="110">
          <template #default="{ row }">{{ SOURCE_LABELS[row.source] ?? row.source }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="说明" min-width="200" show-overflow-tooltip />
      </el-table>

      <div class="page__pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="entries?.total ?? 0"
          :current-page="page"
          :page-size="size"
          @current-change="onPageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.points__summary {
  margin-bottom: 16px;
}

.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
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
