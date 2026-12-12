<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { listDailyReports } from "@/api/kechuang/modules/reports";
import { describeError, toApiError } from "@/api/kechuang/errors";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { reportStatusMeta, scoreStatusMeta } from "@/components/kechuang/statusMeta";
const router = useRouter();
const auth = useAuthStore();
const data = ref(null);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
async function load() {
  loading.value = true;
  try {
    data.value = await listDailyReports({
      page: page.value,
      size: size.value,
      memberId: auth.user?.memberId ?? void 0
    });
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
function goCreate() {
  void router.push({ name: "daily-report-new" });
}
function goDetail(row) {
  void router.push({ name: "daily-report-detail", params: { reportId: row.id } });
}
onMounted(load);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="page__header">
        <span>我的日报</span>
        <el-button v-if="auth.canAuthorReports" type="primary" data-test="create-daily" @click="goCreate">写日报</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="data?.items ?? []" row-key="id">
      <el-table-column prop="reportDate" label="日期" width="120" />
      <el-table-column prop="learningContent" label="学习内容" min-width="220" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="reportStatusMeta(row.status).type" effect="plain">
            {{ reportStatusMeta(row.status).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="评分" width="130">
        <template #default="{ row }">
          <span v-if="row.finalScore !== null">{{ row.finalScore }} 分</span>
          <el-tag v-else :type="scoreStatusMeta(row.scoreStatus).type" effect="plain">
            {{ scoreStatusMeta(row.scoreStatus).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="awardedPoints" label="保底积分" width="90" />
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button link type="primary" @click="goDetail(row)">查看</el-button>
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
  </el-card>
</template>

<style scoped>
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
</style>
