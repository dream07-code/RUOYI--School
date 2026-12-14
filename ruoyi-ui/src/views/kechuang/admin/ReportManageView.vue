<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { listDailyReports, listWeeklyReports } from "@/api/kechuang/modules/reports";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { reportStatusMeta, scoreStatusMeta } from "@/components/kechuang/statusMeta";
import { formatDateTime } from "@/utils/kechuang/datetime";
import ReportDetailDrawer from "@/components/kechuang/report/ReportDetailDrawer.vue";
const props = defineProps(["reportType"]);
const router = useRouter();
const directions = useDirectionsStore();
const data = ref(null);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
const filterDirectionId = ref("");
const filterStatus = ref("");
const drawerVisible = ref(false);
const activeReportId = ref(null);
const title = computed(() => props.reportType === "DAILY" ? "\u65E5\u62A5" : "\u5468\u62A5");
const periodKey = computed(() => props.reportType === "DAILY" ? "reportDate" : "weekStart");
let loadSeq = 0;
async function load() {
  const seq = ++loadSeq;
  loading.value = true;
  try {
    const params = {
      page: page.value,
      size: size.value,
      directionId: filterDirectionId.value || void 0,
      status: filterStatus.value === "" ? void 0 : filterStatus.value
    };
    const result = props.reportType === "DAILY" ? await listDailyReports(params) : await listWeeklyReports(params);
    if (seq === loadSeq) data.value = result;
  } catch (error) {
    if (seq === loadSeq) ElMessage.error(describeError(toApiError(error)));
  } finally {
    if (seq === loadSeq) loading.value = false;
  }
}
function onPageChange(next) {
  page.value = next;
  void load();
}
function onFilterChange() {
  page.value = 1;
  void load();
}
function onVisibilityChange() {
  if (document.visibilityState === "visible") void load();
}
function goReview() {
  void router.push({
    name: props.reportType === "DAILY" ? "admin-daily-report-review" : "admin-weekly-report-review",
    query: filterDirectionId.value ? { directionId: filterDirectionId.value } : {}
  });
}
function openDetail(reportId) {
  activeReportId.value = reportId;
  drawerVisible.value = true;
}
watch(
  () => props.reportType,
  () => {
    page.value = 1;
    filterStatus.value = "";
    data.value = null;
    drawerVisible.value = false;
    activeReportId.value = null;
    void load();
  }
);
onMounted(async () => {
  document.addEventListener("visibilitychange", onVisibilityChange);
  await directions.ensureLoaded();
  await load();
});
onBeforeUnmount(() => {
  document.removeEventListener("visibilitychange", onVisibilityChange);
});
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="page__header">
        <span>{{ title }}管理</span>
        <el-button type="primary" data-test="review-entry" @click="goReview">批阅</el-button>
      </div>
    </template>

    <el-form inline class="page__filter">
      <el-form-item label="方向">
        <el-select v-model="filterDirectionId" clearable placeholder="全部" style="width: 160px" @change="onFilterChange">
          <el-option v-for="d in directions.items" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filterStatus" clearable placeholder="全部" style="width: 120px" @change="onFilterChange">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已提交" value="SUBMITTED" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button :loading="loading" data-test="refresh" @click="load">刷新</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="data?.items ?? []" row-key="id">
      <el-table-column label="成员" min-width="150">
        <template #default="{ row }">
          <div class="member-cell">
            <span class="member-cell__name">{{ row.memberName ?? '未知成员' }}</span>
            <span v-if="row.memberStudentNo" class="member-cell__no">
              {{ row.memberStudentNo }}
            </span>
          </div>
        </template>
      </el-table-column>
      <el-table-column :prop="periodKey" :label="reportType === 'DAILY' ? '日期' : '周开始'" width="120" />
      <el-table-column label="方向" width="120">
        <template #default="{ row }">{{ directions.nameOf(row.directionId) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="reportStatusMeta(row.status).type" effect="plain">
            {{ reportStatusMeta(row.status).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="评分" width="130">
        <template #default="{ row }">
          <span v-if="row.finalScore !== null" class="score-cell">
            {{ row.finalScore }} 分
            <el-tag v-if="row.scoreStatus === 'MANUAL'" size="small" type="primary" effect="plain">
              人工
            </el-tag>
          </span>
          <el-tag v-else :type="scoreStatusMeta(row.scoreStatus).type" effect="plain">
            {{ scoreStatusMeta(row.scoreStatus).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="awardedPoints" label="已入账积分" width="100" />
      <el-table-column label="更新时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.id)">查看 / 评分</el-button>
        </template>
      </el-table-column>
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

    <ReportDetailDrawer
      v-model="drawerVisible"
      :report-type="reportType"
      :report-id="activeReportId"
      @scored="load"
    />
  </el-card>
</template>

<style scoped>
.page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page__filter {
  margin-bottom: 16px;
}

.member-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.member-cell__name {
  font-weight: 500;
}

.member-cell__no {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.score-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.page__pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
