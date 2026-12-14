<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  CircleCheck,
  CircleClose,
  Clock,
  Delete,
  Document,
  Edit,
  Plus,
  Refresh,
  Search,
  Trophy,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as applicationApi from '@/api/credit/application'
import * as catalog from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import ApplicationDetailDrawer from '@/components/credit/ApplicationDetailDrawer.vue'
import {
  PHASE_LABELS,
  STATE_FILTER_OPTIONS,
  aiTagType,
  formatCredit,
  isRejected,
  stateTagType,
  stepClass,
} from '@/utils/credit/application'

const PAGE_SIZE = 12

const router = useRouter()

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const stateFilter = ref(undefined)

const summary = ref(null)
const semester = ref(null)
const noProfile = ref(false)

const drawerOpen = ref(false)
const detailId = ref(null)

const resubmitOpen = ref(false)
const resubmitTarget = ref(null)
const resubmitRemark = ref('')
const submitting = ref(false)

const deleteOpen = ref(false)
const deleteTarget = ref(null)
const deletingId = ref(null)

const writable = computed(() => semester.value?.writable ?? false)

const summaryCards = computed(() => [
  { key: 'total', label: '累计申报', value: summary.value?.total ?? 0, icon: Document, tone: 'blue' },
  { key: 'inProgress', label: '审核中', value: summary.value?.inProgress ?? 0, icon: Clock, tone: 'gold' },
  { key: 'approved', label: '已认定', value: summary.value?.approved ?? 0, icon: CircleCheck, tone: 'green' },
  { key: 'rejected', label: '未通过', value: summary.value?.rejected ?? 0, icon: CircleClose, tone: 'red' },
])

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

/** 非学生账号（如超管）误入本页：后端返回「未绑定学生档案」，改成页面提示而不是弹两次错误。 */
function isNoProfile(e) {
  return e instanceof ApiError && /未绑定学生档案/.test(e.message)
}

async function loadSummary() {
  try {
    summary.value = await applicationApi.mySummary()
  } catch (e) {
    if (isNoProfile(e)) {
      noProfile.value = true
      return
    }
    ElMessage.error(errText(e))
  }
}

async function loadSemester() {
  try {
    semester.value = await catalog.currentSemester()
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

async function load() {
  loading.value = true
  try {
    const result = await applicationApi.pageMyApplications({
      page: page.value,
      size: PAGE_SIZE,
      state: stateFilter.value ?? '',
      keyword: keyword.value.trim() || undefined,
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    if (isNoProfile(e)) {
      noProfile.value = true
      rows.value = []
      total.value = 0
      return
    }
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function refresh() {
  await Promise.all([load(), loadSummary(), loadSemester()])
}

function onSearch() {
  page.value = 1
  void load()
}

function onStateChange() {
  page.value = 1
  void load()
}

function onPageChange(next) {
  page.value = next
  void load()
}

function goCreate() {
  // 菜单生成的路由名由后端按 path 首字母大写拼出（My-applications），按名字跳转会找不到路由，统一用路径
  router.push('/credit/my-applications/new')
}

function goEdit(row) {
  router.push(`/credit/my-applications/${row.id}/edit`)
}

function openDetail(row) {
  detailId.value = row.id
  drawerOpen.value = true
}

function openResubmit(row) {
  resubmitTarget.value = row
  resubmitRemark.value = row.rejectRemark ?? ''
  resubmitOpen.value = true
}

async function confirmResubmit() {
  const target = resubmitTarget.value
  if (!target) return
  submitting.value = true
  try {
    await applicationApi.resubmitApplication(target.id, resubmitRemark.value.trim() || undefined)
    ElMessage.success('已重新提交，将重新进入审核流程')
    resubmitOpen.value = false
    await refresh()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    submitting.value = false
  }
}

function confirmDelete(row) {
  deleteTarget.value = row
  deleteOpen.value = true
}

async function doDelete() {
  const target = deleteTarget.value
  if (!target) return
  deletingId.value = target.id
  try {
    await applicationApi.deleteApplication(target.id)
    ElMessage.success('申报已撤销')
    deleteOpen.value = false
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await refresh()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    deletingId.value = null
  }
}

onMounted(refresh)
</script>

<template>
  <div class="page-container">
    <el-alert
      v-if="noProfile"
      class="notice"
      type="info"
      show-icon
      :closable="false"
      title="当前账号未绑定学生档案，无法进行申报"
      description="本页仅供学生使用。请切换到学生账号登录，或在「学生与学分」中为该账号建立学生档案。"
    />

    <!-- 顶部概览：申报窗口状态 + 学分战绩 -->
    <section class="hero" :class="{ 'hero--closed': !writable }">
      <div class="hero__main">
        <div class="hero__label">{{ semester ? '当前申报周期' : '申报周期' }}</div>
        <h2 class="hero__title">{{ semester?.name ?? '暂无进行中的申报周期' }}</h2>
        <div class="hero__meta">
          <template v-if="semester">
            <span>{{ semester.startDate }} ~ {{ semester.endDate }}</span>
            <el-tag :type="writable ? 'success' : 'danger'" size="small" class="hero__tag">
              {{ writable ? '申报中' : semester.channelStatus === 'CLOSED' ? '通道已关闭' : '不可申报' }}
            </el-tag>
          </template>
          <span v-else>请等待学生处发布申报周期</span>
        </div>
      </div>

      <div class="hero__score">
        <div class="hero__score-value">{{ formatCredit(summary?.totalCredit) }}</div>
        <div class="hero__score-label">已认定学分</div>
        <div v-if="summary && summary.directCredit > 0" class="hero__score-label">
          含学生处加分 {{ formatCredit(summary.directCredit) }}
        </div>
      </div>

      <div class="hero__action">
        <el-tooltip :disabled="writable" content="当前不在申报周期内，无法提交新申报">
          <span>
            <el-button type="primary" size="large" :icon="Plus" :disabled="!writable" @click="goCreate">
              新建申报
            </el-button>
          </span>
        </el-tooltip>
      </div>
    </section>

    <el-alert
      v-if="semester && !writable"
      class="notice"
      type="warning"
      show-icon
      :closable="false"
      :title="
        semester.status !== 'ACTIVE'
          ? `学期「${semester.name}」已锁定，数据不可变更`
          : semester.channelStatus !== 'OPEN'
            ? `学期「${semester.name}」申报通道已关闭`
            : `学期「${semester.name}」当前不在申报周期内`
      "
    />

    <!-- 统计卡片 -->
    <section class="stats">
      <el-card v-for="item in summaryCards" :key="item.key" class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon" :class="`stats__icon--${item.tone}`">
            <el-icon><component :is="item.icon" /></el-icon>
          </div>
          <div>
            <div class="stats__value">{{ item.value }}</div>
            <div class="stats__label">{{ item.label }}</div>
          </div>
        </div>
      </el-card>
    </section>

    <!-- 筛选 -->
    <el-card class="toolbar" shadow="never">
      <div class="toolbar__inner">
        <el-input
          v-model="keyword"
          placeholder="搜索竞赛名称"
          clearable
          class="toolbar__search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        >
          <template #append>
            <el-button :icon="Search" @click="onSearch" />
          </template>
        </el-input>
        <el-select
          v-model="stateFilter"
          placeholder="全部状态"
          clearable
          class="toolbar__select"
          @change="onStateChange"
        >
          <el-option
            v-for="opt in STATE_FILTER_OPTIONS"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
      </div>
    </el-card>

    <!-- 卡片列表 -->
    <div v-loading="loading">
      <el-empty
        v-if="!loading && rows.length === 0"
        class="empty"
        :description="
          noProfile
            ? '当前账号没有学生档案'
            : keyword || stateFilter
              ? '没有符合条件的申报记录'
              : '还没有申报记录，去提交第一条吧'
        "
      >
        <el-button v-if="writable && !keyword && !stateFilter" type="primary" :icon="Plus" @click="goCreate">
          新建申报
        </el-button>
      </el-empty>

      <div v-else class="grid">
        <article v-for="row in rows" :key="row.id" class="app-card">
          <header class="app-card__head">
            <div class="app-card__title-row">
              <el-icon class="app-card__icon"><Trophy /></el-icon>
              <h3 class="app-card__title" :title="row.competitionName">{{ row.competitionName }}</h3>
            </div>
            <el-tag :type="stateTagType(row.state)" size="small">{{ row.stateText }}</el-tag>
          </header>

          <div class="app-card__tags">
            <el-tag type="info" size="small">{{ row.competitionLevel }}</el-tag>
            <el-tag type="primary" size="small">{{ row.awardLevel }}</el-tag>
            <el-tag size="small" effect="plain">{{ row.position }}</el-tag>
            <el-tag v-if="row.aiOverall" :type="aiTagType(row.aiOverall)" size="small">
              AI {{ row.aiOverallText }}
            </el-tag>
          </div>

          <div v-if="row.state === 'FINAL_APPROVED' && row.finalCredit != null" class="app-card__credit">
            <span class="app-card__credit-value">{{ formatCredit(row.finalCredit) }}</span>
            <span class="app-card__credit-unit">学分（已认定）</span>
          </div>

          <div v-if="isRejected(row.state)" class="app-card__reject">
            <el-icon><CircleClose /></el-icon>
            <span>{{ row.rejectRemark || '本次申报未通过审核' }}</span>
          </div>
          <div v-else class="phase">
            <div
              v-for="(label, index) in PHASE_LABELS"
              :key="label"
              class="phase__seg"
              :class="stepClass(row.state, index)"
            >
              <span class="phase__dot" />
              <span class="phase__label">{{ label }}</span>
            </div>
          </div>

          <div class="app-card__meta">
            <span>获奖时间 {{ row.awardTime }}</span>
            <span v-if="row.certificateNo">· 证书 {{ row.certificateNo }}</span>
            <span>· 附件 {{ row.attachmentCount }} 份</span>
          </div>

          <footer class="app-card__foot">
            <el-button link type="primary" size="small" @click="openDetail(row)">查看详情</el-button>
            <div class="app-card__ops">
              <el-button
                v-if="row.state === 'REJECTED'"
                link
                type="danger"
                size="small"
                :icon="Refresh"
                @click="openResubmit(row)"
              >
                重新提交
              </el-button>
              <el-button v-if="row.editable" link type="primary" size="small" :icon="Edit" @click="goEdit(row)">
                编辑
              </el-button>
              <el-button
                v-if="row.editable"
                link
                type="danger"
                size="small"
                :icon="Delete"
                :loading="deletingId === row.id"
                @click="confirmDelete(row)"
              >
                撤销
              </el-button>
            </div>
          </footer>
        </article>
      </div>

      <div v-if="total > PAGE_SIZE" class="pager">
        <el-pagination
          :current-page="page"
          :page-size="PAGE_SIZE"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="onPageChange"
        />
      </div>
    </div>

    <!-- 详情抽屉 -->
    <ApplicationDetailDrawer v-model:open="drawerOpen" :application-id="detailId" />

    <!-- 重新提交 -->
    <el-dialog v-model="resubmitOpen" title="重新提交申报" width="480px">
      <p class="resubmit__hint">重提后将重新进入 AI 与人工审核流程。</p>
      <el-input
        v-model="resubmitRemark"
        placeholder="补充说明（选填，例如已更换清晰的证明材料）"
        :maxlength="255"
        class="resubmit__input"
      />
      <template #footer>
        <el-button @click="resubmitOpen = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="confirmResubmit">确认重提</el-button>
      </template>
    </el-dialog>

    <!-- 撤销 -->
    <el-dialog v-model="deleteOpen" title="撤销申报" width="440px">
      <p class="resubmit__hint">
        撤销后该申报将不再出现在你的申报列表中，需要重新申报时请再次提交。
      </p>
      <p class="resubmit__target">{{ deleteTarget?.competitionName }}</p>
      <template #footer>
        <el-button @click="deleteOpen = false">再想想</el-button>
        <el-button type="danger" :loading="deletingId !== null" @click="doDelete">确认撤销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 24px;
  border-radius: 12px;
  color: #fff;
  background: linear-gradient(120deg, #1677ff 0%, #4096ff 55%, #69b1ff 100%);
  box-shadow: 0 6px 18px rgb(22 119 255 / 22%);
}

.hero--closed {
  background: linear-gradient(120deg, #595959 0%, #8c8c8c 100%);
  box-shadow: none;
}

.hero__main {
  flex: 1;
  min-width: 0;
}

.hero__label {
  font-size: 12px;
  letter-spacing: 1px;
  opacity: 0.85;
}

.hero__title {
  margin: 4px 0 8px;
  font-size: 22px;
  font-weight: 600;
  color: #fff;
}

.hero__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13px;
  opacity: 0.95;
}

.hero__tag {
  margin: 0;
}

.hero__score {
  text-align: center;
  padding: 0 12px;
}

.hero__score-value {
  font-size: 34px;
  font-weight: 700;
  line-height: 1.1;
}

.hero__score-label {
  margin-top: 4px;
  font-size: 12px;
  opacity: 0.9;
}

.stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin: 16px 0;
}

.stats__card {
  border-radius: 10px;
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important;
  border: none;
}

.stats__body {
  display: flex;
  align-items: center;
  gap: 14px;
}

.stats__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 10px;
  font-size: 20px;
}

.stats__icon--blue {
  color: #1677ff;
  background: #e6f4ff;
}

.stats__icon--gold {
  color: #d48806;
  background: #fffbe6;
}

.stats__icon--green {
  color: #389e0d;
  background: #f6ffed;
}

.stats__icon--red {
  color: #cf1322;
  background: #fff1f0;
}

.stats__value {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.2;
}

.stats__label {
  font-size: 13px;
  color: rgb(0 0 0 / 45%);
}

.toolbar {
  border-radius: 10px;
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important;
  border: none;
}

.toolbar__inner {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.toolbar__search {
  flex: 1 1 240px;
  max-width: 360px;
}

.toolbar__select {
  width: 180px;
}

.notice {
  margin-top: 16px;
  border-radius: 10px;
}

.empty {
  margin-top: 48px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.app-card {
  display: flex;
  flex-direction: column;
  padding: 16px;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
  transition: box-shadow 0.2s, transform 0.2s;
}

.app-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgb(0 0 0 / 8%);
}

.app-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.app-card__title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.app-card__icon {
  color: #1677ff;
  font-size: 16px;
}

.app-card__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.app-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.app-card__credit {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin: 14px 0 4px;
}

.app-card__credit-value {
  font-size: 26px;
  font-weight: 700;
  color: #1677ff;
  line-height: 1;
}

.app-card__credit-unit {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.app-card__reject {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 12px 0 4px;
  padding: 8px 10px;
  font-size: 12px;
  color: #cf1322;
  background: #fff1f0;
  border-radius: 8px;
}

.phase {
  display: flex;
  gap: 4px;
  margin: 14px 0 4px;
}

.phase__seg {
  flex: 1;
  min-width: 0;
  text-align: center;
}

.phase__dot {
  display: block;
  height: 4px;
  border-radius: 2px;
  background: #f0f0f0;
}

.phase__seg.is-done .phase__dot {
  background: #52c41a;
}

.phase__seg.is-current .phase__dot {
  background: #1677ff;
}

.phase__label {
  display: block;
  margin-top: 6px;
  font-size: 10px;
  color: rgb(0 0 0 / 45%);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.phase__seg.is-current .phase__label {
  color: #1677ff;
}

.app-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 10px;
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.app-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #f5f5f5;
}

.app-card__ops {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

.resubmit__hint {
  font-size: 13px;
  color: rgb(0 0 0 / 65%);
}

.resubmit__input {
  margin-top: 8px;
}

.resubmit__target {
  margin: 8px 0 0;
  font-weight: 600;
  color: rgb(0 0 0 / 88%);
}

@media (max-width: 992px) {
  .stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .hero {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .hero__score {
    padding: 0;
    text-align: left;
  }

  .hero__action {
    width: 100%;
  }

  .hero__action :deep(.el-button) {
    width: 100%;
  }

  .grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
