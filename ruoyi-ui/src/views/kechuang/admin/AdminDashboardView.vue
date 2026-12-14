<script setup>
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { getAdminDashboard } from "@/api/kechuang/modules/dashboard";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { DataAnalysis, Document, Memo, UserFilled } from "@element-plus/icons-vue";
import AttentionList from "@/components/kechuang/dashboard/AttentionList.vue";
import DashboardEmptyState from "@/components/kechuang/dashboard/DashboardEmptyState.vue";
import DashboardErrorState from "@/components/kechuang/dashboard/DashboardErrorState.vue";
import DashboardHeader from "@/components/kechuang/dashboard/DashboardHeader.vue";
import DashboardOverviewStrip from "@/components/kechuang/dashboard/DashboardOverviewStrip.vue";
import DashboardSection from "@/components/kechuang/dashboard/DashboardSection.vue";
import DashboardSkeleton from "@/components/kechuang/dashboard/DashboardSkeleton.vue";
import DashboardTrendChart from "@/components/kechuang/dashboard/DashboardTrendChart.vue";
const router = useRouter();
const range = ref("30d");
const data = ref(null);
const loading = ref(false);
const error = ref("");
const updatedAt = ref(null);
const overviewItems = computed(() => {
  const overview = data.value?.overview;
  if (!overview) return [];
  return [
    { key: "active", label: "\u5728\u7C4D\u5B66\u751F", value: overview.activeStudents, hint: `\u5B66\u751F\u603B\u6570 ${overview.totalStudents}`, emphasis: true },
    { key: "leaders", label: "\u65B9\u5411\u8D1F\u8D23\u4EBA", value: overview.directionLeaders, hint: "\u8D1F\u8D23\u65B9\u5411\u6388\u6743\u7BA1\u7406" },
    { key: "removed", label: "\u5DF2\u79FB\u51FA\u5B66\u751F", value: overview.removedStudents, hint: "\u5386\u53F2\u8BB0\u5F55\u4ECD\u53EF\u6062\u590D" },
    { key: "today", label: "\u4ECA\u65E5\u65E5\u62A5", value: overview.todayDailySubmitted, hint: "\u5DF2\u6B63\u5F0F\u63D0\u4EA4" },
    { key: "daily", label: "\u65E5\u62A5\u5B8C\u6210\u7387", value: overview.dailyCompletionRate.toFixed(1), suffix: "%", hint: "\u5F53\u524D\u7EDF\u8BA1\u8303\u56F4" },
    { key: "weekly", label: "\u5468\u62A5\u5B8C\u6210\u7387", value: overview.weeklyCompletionRate.toFixed(1), suffix: "%", hint: "\u5F53\u524D\u7EDF\u8BA1\u8303\u56F4" },
    { key: "pending", label: "\u5F85 AI \u8BC4\u5206", value: overview.pendingAi, hint: `\u5931\u8D25 ${overview.failedAi} \xB7 \u5F85\u590D\u6838 ${overview.pendingReview}` },
    { key: "oj", label: "\u5F85\u5224\u5B9A OJ", value: overview.pendingOj, hint: "\u4E0D\u542B\u4EE3\u7801\u548C\u6D4B\u8BD5\u6570\u636E", emphasis: true }
  ];
});
const pendingTotal = computed(() => {
  const overview = data.value?.overview;
  return overview ? overview.pendingAi + overview.failedAi + overview.pendingReview + overview.pendingOj : 0;
});
const maxDirectionStudents = computed(
  () => Math.max(1, ...(data.value?.directions ?? []).map((item) => item.activeStudents))
);
const ACTIVITY_LABELS = {
  MEMBER_CREATED: "\u6DFB\u52A0\u6210\u5458",
  MEMBER_RESTORED: "\u6062\u590D\u6210\u5458",
  MEMBER_REMOVED: "\u79FB\u51FA\u6210\u5458",
  POINTS_ADDED: "\u79EF\u5206\u8C03\u6574",
  LEADER_APPOINTED: "\u4EFB\u547D\u8D1F\u8D23\u4EBA",
  PASSWORD_RESET: "\u5BC6\u7801\u91CD\u7F6E",
  ACCOUNT_CORRECTED: "\u8D26\u53F7\u66F4\u6B63",
  OJ_ASSESSMENT_PUBLISHED: "\u53D1\u5E03 OJ \u8003\u6838",
  REPORT_REVIEWED: "\u62A5\u544A\u590D\u6838"
};
const activityLabel = (item) => ACTIVITY_LABELS[item.type] ?? item.type;
function formatDateTime(value) {
  return new Intl.DateTimeFormat("zh-CN", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  }).format(new Date(value));
}
async function load() {
  loading.value = true;
  error.value = "";
  try {
    data.value = await getAdminDashboard(range.value);
    updatedAt.value = (/* @__PURE__ */ new Date()).toISOString();
  } catch (loadError) {
    const apiError = toApiError(loadError);
    if (apiError.isForbidden) {
      await router.replace("/admin");
      return;
    }
    error.value = describeError(apiError);
  } finally {
    loading.value = false;
  }
}
function onRangeChange(value) {
  range.value = value;
  void load();
}
onMounted(load);
</script>

<template>
  <div class="role-dashboard">
    <DashboardHeader
      title="管理数据看板"
      description="查看学院规模、报告完成度、评分风险和 OJ 判定状态。"
      :range="range"
      :updated-at="updatedAt"
      :loading="loading"
      @update:range="onRangeChange"
      @refresh="load"
    />

    <DashboardErrorState v-if="error && !data" :message="error" show-back @retry="load" @back="router.push('/admin')" />

    <template v-else-if="!data">
      <DashboardSkeleton :rows="4" :height="120" />
      <div class="dashboard-grid dashboard-grid--main">
        <DashboardSkeleton :rows="6" :height="360" />
        <DashboardSkeleton :rows="5" :height="360" />
      </div>
    </template>

    <template v-else>
      <DashboardOverviewStrip :items="overviewItems" />

      <div class="dashboard-grid dashboard-grid--main">
        <DashboardSection
          title="提交与积分趋势"
          :subtitle="`最近 ${range === '7d' ? '7' : '30'} 天，图表提供数据表替代`"
          :loading="loading"
          :min-height="390"
        >
          <DashboardTrendChart :points="data.trends" aria-label="管理员提交、评分与积分趋势" />
        </DashboardSection>

        <DashboardSection
          title="需要处理"
          :subtitle="`当前共 ${pendingTotal} 项风险或待办，最多展示 10 条`"
          action-label="查看审计"
          action-to="/admin/audits"
          :loading="loading"
          :min-height="390"
        >
          <DashboardEmptyState
            v-if="data.attention.length === 0"
            title="暂无待处理事项"
            description="评分、人工复核和 OJ 判定目前没有需要立即处理的记录。"
            action-label="查看日报"
            @action="router.push('/admin/reports/daily')"
          />
          <AttentionList v-else :items="data.attention" />
        </DashboardSection>
      </div>

      <DashboardSection
        title="方向对比"
        subtitle="完成率、平均积分与待处理数量"
        :loading="loading"
        :min-height="360"
      >
        <div class="direction-layout">
          <div class="direction-bars" aria-label="各方向在籍学生数量">
            <div v-for="item in data.directions" :key="item.directionId" class="direction-bar">
              <span>{{ item.directionName }}</span>
              <div class="bar-track">
                <i :style="{ width: `${(item.activeStudents / maxDirectionStudents) * 100}%` }"></i>
              </div>
              <strong>{{ item.activeStudents }}</strong>
            </div>
          </div>

          <div class="table-scroll" tabindex="0" aria-label="方向数据表，可横向滚动">
            <table>
              <thead>
                <tr>
                  <th>方向</th>
                  <th>在籍学生</th>
                  <th>日报完成</th>
                  <th>周报完成</th>
                  <th>平均积分</th>
                  <th>待处理</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in data.directions" :key="item.directionId">
                  <td><strong>{{ item.directionName }}</strong></td>
                  <td>{{ item.activeStudents }}</td>
                  <td>{{ item.dailyCompletionRate.toFixed(1) }}%</td>
                  <td>{{ item.weeklyCompletionRate.toFixed(1) }}%</td>
                  <td>{{ item.averagePoints.toFixed(1) }}</td>
                  <td>{{ item.pendingItems }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </DashboardSection>

      <div class="dashboard-grid dashboard-grid--bottom">
        <DashboardSection
          title="最近动态"
          action-label="查看审计记录"
          action-to="/admin/audits"
          :loading="loading"
          :min-height="310"
        >
          <ul class="activity-list">
            <li v-for="(item, index) in data.recentActivity" :key="`${item.type}-${item.occurredAt}`">
              <span class="activity-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <div>
                <strong>{{ activityLabel(item) }}</strong>
                <p>{{ item.summary }}</p>
              </div>
              <time>{{ formatDateTime(item.occurredAt) }}</time>
            </li>
          </ul>
        </DashboardSection>

        <DashboardSection
          title="OJ 考核摘要"
          subtitle="仅展示安全状态，不显示代码、测试数据或判题输出"
          action-label="进入 OJ 考核"
          action-to="/oj/assessments"
          :loading="loading"
          :min-height="310"
        >
          <div class="oj-summary">
            <div><el-icon><DataAnalysis /></el-icon><span>待判定</span><strong>{{ data.overview.pendingOj }}</strong></div>
            <div><el-icon><Memo /></el-icon><span>待人工复核</span><strong>{{ data.overview.pendingReview }}</strong></div>
            <div><el-icon><Document /></el-icon><span>评分失败</span><strong>{{ data.overview.failedAi }}</strong></div>
            <div><el-icon><UserFilled /></el-icon><span>待 AI 评分</span><strong>{{ data.overview.pendingAi }}</strong></div>
          </div>
        </DashboardSection>
      </div>
    </template>
  </div>
</template>

<style scoped>
.role-dashboard {
  max-width: 1540px;
  margin: 0 auto;
}

.dashboard-grid {
  display: grid;
  gap: 16px;
}

.dashboard-grid--main {
  margin-top: 16px;
  grid-template-columns: minmax(0, 1.75fr) minmax(320px, 0.85fr);
}

.dashboard-grid--bottom {
  margin-top: 16px;
  grid-template-columns: minmax(0, 1.35fr) minmax(320px, 0.75fr);
}

.direction-layout {
  display: grid;
  align-items: start;
  grid-template-columns: minmax(280px, 0.8fr) minmax(620px, 1.5fr);
  gap: 22px;
}

.direction-bars {
  display: flex;
  flex-direction: column;
  gap: 13px;
}

.direction-bar {
  display: grid;
  align-items: center;
  grid-template-columns: 112px 1fr 32px;
  gap: 10px;
  color: var(--app-muted);
  font-size: 11px;
}

.bar-track {
  height: 8px;
  overflow: hidden;
  border-radius: 4px;
  background: var(--app-surface-soft);
}

.bar-track i {
  display: block;
  height: 100%;
  background: var(--app-brand);
}

.direction-bar strong {
  color: var(--app-ink);
  text-align: right;
}

.table-scroll {
  overflow-x: auto;
  border: 1px solid var(--app-border);
  border-radius: 6px;
}

table {
  width: 100%;
  min-width: 680px;
  border-collapse: collapse;
}

th,
td {
  height: 43px;
  padding: 9px 11px;
  text-align: left;
  border-bottom: 1px solid var(--app-border);
}

th {
  color: var(--app-muted);
  font-size: 10px;
  background: var(--app-surface-soft);
}

td {
  color: var(--app-ink);
  font-size: 12px;
}

.activity-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.activity-list li {
  display: grid;
  min-height: 58px;
  align-items: center;
  grid-template-columns: 34px 1fr 92px;
  gap: 11px;
  border-bottom: 1px solid var(--app-border);
}

.activity-list li:last-child {
  border-bottom: 0;
}

.activity-index {
  color: var(--app-brand);
  font-size: 10px;
  font-weight: 800;
}

.activity-list strong {
  color: var(--app-ink);
  font-size: 11px;
}

.activity-list p {
  margin: 3px 0 0;
  color: var(--app-muted);
  font-size: 10px;
  line-height: 1.5;
}

.activity-list time {
  color: var(--app-muted);
  font-size: 10px;
  text-align: right;
}

.oj-summary {
  display: grid;
  min-height: 190px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.oj-summary > div {
  display: grid;
  min-height: 88px;
  align-content: center;
  padding: 14px;
  border: 1px solid var(--app-border);
  border-radius: 7px;
  background: var(--app-surface-soft);
}

.oj-summary .el-icon {
  color: var(--app-brand);
  font-size: 18px;
}

.oj-summary span {
  margin-top: 7px;
  color: var(--app-muted);
  font-size: 10px;
}

.oj-summary strong {
  margin-top: 4px;
  color: var(--app-ink);
  font-size: 23px;
}

@media (max-width: 1120px) {
  .dashboard-grid--main,
  .dashboard-grid--bottom,
  .direction-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .direction-bar {
    grid-template-columns: 92px 1fr 28px;
  }

  .activity-list li {
    grid-template-columns: 28px 1fr;
  }

  .activity-list time {
    display: none;
  }
}
</style>
