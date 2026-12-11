<script setup>
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { getDirectionRanking, getMyRanking, getOverallRanking } from "@/api/kechuang/modules/rankings";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { useDirectionsStore } from "@/store/modules/kechuangDirections";
import { shouldShowPersonalRankings } from "@/views/kechuang/shared/rankingVisibility";
const auth = useAuthStore();
const directions = useDirectionsStore();
const activeTab = ref("overall");
const loading = ref(false);
const overall = ref(null);
const direction = ref(null);
const monthly = ref(null);
const myOverall = ref(null);
const myMonthly = ref(null);
const selectedDirectionId = ref("");
const page = ref(1);
const size = ref(20);
const showPersonalRankings = computed(() => shouldShowPersonalRankings(auth.role));
const directionOptions = computed(
  () => directions.items.map((item) => ({ value: item.id, label: item.name }))
);
async function loadOverall() {
  loading.value = true;
  try {
    overall.value = await getOverallRanking({ page: page.value, size: size.value });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function loadDirection() {
  loading.value = true;
  try {
    const dirId = selectedDirectionId.value || auth.user?.directionId;
    if (!dirId) return;
    direction.value = await getDirectionRanking(dirId, { page: page.value, size: size.value });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
function onDirectionChange() {
  page.value = 1;
  void loadDirection();
}
function currentBusinessMonth() {
  const now = new Date(Date.now() + 8 * 36e5);
  return `${now.getUTCFullYear()}-${String(now.getUTCMonth() + 1).padStart(2, "0")}`;
}
async function loadMonthly() {
  loading.value = true;
  try {
    monthly.value = await getOverallRanking({
      period: "MONTH",
      month: currentBusinessMonth(),
      page: page.value,
      size: size.value
    });
  } catch (error) {
    ElMessage.error(describeError(toApiError(error)));
  } finally {
    loading.value = false;
  }
}
async function loadMyRankings() {
  if (!showPersonalRankings.value) return;
  const [overallResult, monthlyResult] = await Promise.allSettled([
    getMyRanking({ period: "ALL_TIME" }),
    getMyRanking({ period: "MONTH", month: currentBusinessMonth() })
  ]);
  if (overallResult.status === "fulfilled") myOverall.value = overallResult.value;
  if (monthlyResult.status === "fulfilled") myMonthly.value = monthlyResult.value;
}
function onPageChange(next) {
  page.value = next;
  if (activeTab.value === "overall") void loadOverall();
  else if (activeTab.value === "direction") void loadDirection();
  else void loadMonthly();
}
function onTabChange() {
  page.value = 1;
  if (activeTab.value === "overall") void loadOverall();
  else if (activeTab.value === "direction") void loadDirection();
  else void loadMonthly();
}
onMounted(async () => {
  await directions.ensureLoaded().catch(() => void 0);
  selectedDirectionId.value = auth.user?.directionId ?? directions.items[0]?.id ?? "";
  await Promise.all([loadOverall(), loadMyRankings()]);
});
</script>

<template>
  <div>
    <el-row v-if="showPersonalRankings" :gutter="16" class="rankings__me">
      <el-col :span="12">
        <el-card shadow="never">
          <el-statistic title="我的总排名" :value="myOverall?.overallRank ?? '未上榜'" :suffix="`/ ${myOverall?.overallCount ?? 0}`" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <el-statistic title="我的本月排名" :value="myMonthly?.overallRank ?? '未上榜'" :suffix="`/ ${myMonthly?.overallCount ?? 0}`" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>排行榜</template>

      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="总榜" name="overall" />
        <el-tab-pane label="方向榜" name="direction" />
        <el-tab-pane label="月度榜" name="monthly" />
      </el-tabs>

      <el-form v-if="activeTab === 'direction'" inline class="rankings__direction-filter">
        <el-form-item label="方向">
          <el-select
            v-model="selectedDirectionId"
            data-test="direction-select"
            style="width: 200px"
            @change="onDirectionChange"
          >
            <el-option
              v-for="option in directionOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="activeTab === 'overall' ? (overall?.items ?? []) : activeTab === 'direction' ? (direction?.items ?? []) : (monthly?.items ?? [])" row-key="memberId">
        <el-table-column prop="rank" label="排名" width="80" />
        <el-table-column prop="displayName" label="姓名" width="120" />
        <el-table-column prop="directionName" label="方向" width="140" />
        <el-table-column prop="points" label="积分" width="100" />
      </el-table>

      <div class="page__pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="activeTab === 'overall' ? (overall?.total ?? 0) : activeTab === 'direction' ? (direction?.total ?? 0) : (monthly?.total ?? 0)"
          :current-page="page"
          :page-size="size"
          @current-change="onPageChange"
        />
      </div>

      <el-alert
        v-if="activeTab === 'monthly'"
        type="info"
        :closable="false"
        show-icon
        title="月度积分仅用于展示，不触发淘汰或移出。"
        class="rankings__tip"
      />
    </el-card>
  </div>
</template>

<style scoped>
.rankings__me {
  margin-bottom: 16px;
}

.rankings__direction-filter {
  margin-bottom: 8px;
}

.page__pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.rankings__tip {
  margin-top: 16px;
}
</style>
