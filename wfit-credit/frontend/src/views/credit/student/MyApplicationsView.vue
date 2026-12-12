<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Alert,
  Button,
  Card,
  Empty,
  InputSearch,
  Modal,
  Pagination,
  Select,
  Space,
  Spin,
  Tag,
  Tooltip,
  message,
} from 'ant-design-vue'
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  CloseCircleOutlined,
  DeleteOutlined,
  EditOutlined,
  FileTextOutlined,
  PlusOutlined,
  ReloadOutlined,
  TrophyOutlined,
} from '@ant-design/icons-vue'

import * as applicationApi from '@/api/application'
import * as catalog from '@/api/catalog'
import { ApiError } from '@/api/http'
import ApplicationDetailDrawer from '@/components/ApplicationDetailDrawer.vue'
import type { Application, ApplicationState, ApplicationSummary, Semester } from '@/types/api'
import {
  PHASE_LABELS,
  STATE_FILTER_OPTIONS,
  aiColor,
  formatCredit,
  isRejected,
  stateColor,
  stepClass,
} from '@/utils/application'

const PAGE_SIZE = 12

const router = useRouter()

const loading = ref(false)
const rows = ref<Application[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const stateFilter = ref<ApplicationState | undefined>(undefined)

const summary = ref<ApplicationSummary | null>(null)
const semester = ref<Semester | null>(null)

const drawerOpen = ref(false)
const detailId = ref<number | null>(null)

const resubmitOpen = ref(false)
const resubmitTarget = ref<Application | null>(null)
const resubmitRemark = ref('')
const submitting = ref(false)

const deleteOpen = ref(false)
const deleteTarget = ref<Application | null>(null)
const deletingId = ref<number | null>(null)

const writable = computed(() => semester.value?.writable ?? false)

const summaryCards = computed(() => [
  { key: 'total', label: '累计申报', value: summary.value?.total ?? 0, icon: FileTextOutlined, tone: 'blue' },
  { key: 'inProgress', label: '审核中', value: summary.value?.inProgress ?? 0, icon: ClockCircleOutlined, tone: 'gold' },
  { key: 'approved', label: '已认定', value: summary.value?.approved ?? 0, icon: CheckCircleOutlined, tone: 'green' },
  { key: 'rejected', label: '未通过', value: summary.value?.rejected ?? 0, icon: CloseCircleOutlined, tone: 'red' },
])

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function loadSummary(): Promise<void> {
  try {
    summary.value = await applicationApi.mySummary()
  } catch (e) {
    message.error(errText(e))
  }
}

async function loadSemester(): Promise<void> {
  try {
    semester.value = await catalog.currentSemester()
  } catch (e) {
    message.error(errText(e))
  }
}

async function load(): Promise<void> {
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
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function refresh(): Promise<void> {
  await Promise.all([load(), loadSummary(), loadSemester()])
}

function onSearch(): void {
  page.value = 1
  void load()
}

function onStateChange(): void {
  page.value = 1
  void load()
}

function onPageChange(next: number): void {
  page.value = next
  void load()
}

function goCreate(): void {
  router.push({ name: 'my-application-new' })
}

function goEdit(row: Application): void {
  router.push({ name: 'my-application-edit', params: { id: String(row.id) } })
}

function openDetail(row: Application): void {
  detailId.value = row.id
  drawerOpen.value = true
}

function openResubmit(row: Application): void {
  resubmitTarget.value = row
  resubmitRemark.value = row.rejectRemark ?? ''
  resubmitOpen.value = true
}

async function confirmResubmit(): Promise<void> {
  const target = resubmitTarget.value
  if (!target) {
    return
  }
  submitting.value = true
  try {
    await applicationApi.resubmitApplication(target.id, resubmitRemark.value.trim() || undefined)
    message.success('已重新提交，将重新进入审核流程')
    resubmitOpen.value = false
    await refresh()
  } catch (e) {
    message.error(errText(e))
  } finally {
    submitting.value = false
  }
}

function confirmDelete(row: Application): void {
  deleteTarget.value = row
  deleteOpen.value = true
}

async function doDelete(): Promise<void> {
  const target = deleteTarget.value
  if (!target) {
    return
  }
  deletingId.value = target.id
  try {
    await applicationApi.deleteApplication(target.id)
    message.success('申报已撤销')
    deleteOpen.value = false
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await refresh()
  } catch (e) {
    message.error(errText(e))
  } finally {
    deletingId.value = null
  }
}

onMounted(refresh)
</script>

<template>
  <div class="page-container">
    <!-- 顶部概览：申报窗口状态 + 学分战绩 -->
    <section class="hero" :class="{ 'hero--closed': !writable }">
      <div class="hero__main">
        <div class="hero__label">{{ semester ? '当前申报周期' : '申报周期' }}</div>
        <h2 class="hero__title">{{ semester?.name ?? '暂无进行中的申报周期' }}</h2>
        <div class="hero__meta">
          <template v-if="semester">
            <span>{{ semester.startDate }} ~ {{ semester.endDate }}</span>
            <Tag :color="writable ? 'green' : 'red'" class="hero__tag">
              {{ writable ? '申报中' : semester.channelStatus === 'CLOSED' ? '通道已关闭' : '不可申报' }}
            </Tag>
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
        <Tooltip :title="writable ? '' : '当前不在申报周期内，无法提交新申报'">
          <Button type="primary" size="large" :disabled="!writable" @click="goCreate">
            <template #icon><PlusOutlined /></template>
            新建申报
          </Button>
        </Tooltip>
      </div>
    </section>

    <Alert
      v-if="semester && !writable"
      class="notice"
      type="warning"
      show-icon
      :message="
        semester.status !== 'ACTIVE'
          ? `学期「${semester.name}」已锁定，数据不可变更`
          : semester.channelStatus !== 'OPEN'
            ? `学期「${semester.name}」申报通道已关闭`
            : `学期「${semester.name}」当前不在申报周期内`
      "
    />

    <!-- 统计卡片 -->
    <section class="stats">
      <Card v-for="item in summaryCards" :key="item.key" class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon" :class="`stats__icon--${item.tone}`">
            <component :is="item.icon" />
          </div>
          <div>
            <div class="stats__value">{{ item.value }}</div>
            <div class="stats__label">{{ item.label }}</div>
          </div>
        </div>
      </Card>
    </section>

    <!-- 筛选 -->
    <Card class="toolbar" :bordered="false">
      <div class="toolbar__inner">
        <InputSearch
          v-model:value="keyword"
          placeholder="搜索竞赛名称"
          allow-clear
          class="toolbar__search"
          @search="onSearch"
        />
        <Select
          v-model:value="stateFilter"
          :options="STATE_FILTER_OPTIONS"
          placeholder="全部状态"
          allow-clear
          class="toolbar__select"
          @change="onStateChange"
        />
        <Button @click="refresh">
          <template #icon><ReloadOutlined /></template>
          刷新
        </Button>
      </div>
    </Card>

    <!-- 卡片列表 -->
    <Spin :spinning="loading">
      <Empty
        v-if="!loading && rows.length === 0"
        class="empty"
        :description="keyword || stateFilter ? '没有符合条件的申报记录' : '还没有申报记录，去提交第一条吧'"
      >
        <Button v-if="writable && !keyword && !stateFilter" type="primary" @click="goCreate">
          <template #icon><PlusOutlined /></template>
          新建申报
        </Button>
      </Empty>

      <div v-else class="grid">
        <article v-for="row in rows" :key="row.id" class="app-card">
          <header class="app-card__head">
            <div class="app-card__title-row">
              <TrophyOutlined class="app-card__icon" />
              <h3 class="app-card__title" :title="row.competitionName">{{ row.competitionName }}</h3>
            </div>
            <Tag :color="stateColor(row.state)">{{ row.stateText }}</Tag>
          </header>

          <div class="app-card__tags">
            <Tag>{{ row.competitionLevel }}</Tag>
            <Tag color="blue">{{ row.awardLevel }}</Tag>
            <Tag color="purple">{{ row.position }}</Tag>
            <Tag v-if="row.aiOverall" :color="aiColor(row.aiOverall)">
              AI {{ row.aiOverallText }}
            </Tag>
          </div>

          <div v-if="row.state === 'FINAL_APPROVED' && row.finalCredit != null" class="app-card__credit">
            <span class="app-card__credit-value">{{ formatCredit(row.finalCredit) }}</span>
            <span class="app-card__credit-unit">学分（已认定）</span>
          </div>

          <div v-if="isRejected(row.state)" class="app-card__reject">
            <CloseCircleOutlined />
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
            <Button type="link" size="small" @click="openDetail(row)">查看详情</Button>
            <Space :size="4">
              <Button
                v-if="row.state === 'REJECTED'"
                type="link"
                size="small"
                danger
                @click="openResubmit(row)"
              >
                <template #icon><ReloadOutlined /></template>
                重新提交
              </Button>
              <Button v-if="row.editable" type="link" size="small" @click="goEdit(row)">
                <template #icon><EditOutlined /></template>
                编辑
              </Button>
              <Button
                v-if="row.editable"
                type="link"
                size="small"
                danger
                :loading="deletingId === row.id"
                @click="confirmDelete(row)"
              >
                <template #icon><DeleteOutlined /></template>
                撤销
              </Button>
            </Space>
          </footer>
        </article>
      </div>

      <div v-if="total > PAGE_SIZE" class="pager">
        <Pagination
          :current="page"
          :page-size="PAGE_SIZE"
          :total="total"
          :show-size-changer="false"
          @change="onPageChange"
        />
      </div>
    </Spin>

    <!-- 详情抽屉 -->
    <ApplicationDetailDrawer v-model:open="drawerOpen" :application-id="detailId" />

    <!-- 重新提交 -->
    <Modal
      v-model:open="resubmitOpen"
      title="重新提交申报"
      ok-text="确认重提"
      cancel-text="取消"
      :confirm-loading="submitting"
      @ok="confirmResubmit"
    >
      <p class="resubmit__hint">
        重提后将重新进入 AI 与人工审核流程。
      </p>
      <InputSearch
        v-model:value="resubmitRemark"
        placeholder="补充说明（选填，例如已更换清晰的证明材料）"
        :maxlength="255"
        enter-button=""
        class="resubmit__input"
      />
    </Modal>

    <!-- 撤销：物理删除且不可恢复，必须二次确认 -->
    <Modal
      v-model:open="deleteOpen"
      title="撤销申报"
      ok-text="确认撤销"
      cancel-text="再想想"
      ok-type="danger"
      :confirm-loading="deletingId !== null"
      @ok="doDelete"
    >
      <p class="resubmit__hint">
        撤销后该申报将不再出现在你的申报列表中，需要重新申报时请再次提交。
      </p>
      <p class="resubmit__target">{{ deleteTarget?.competitionName }}</p>
    </Modal>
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
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%);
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
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%);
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
  transition:
    box-shadow 0.2s,
    transform 0.2s;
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
  /* flex 项默认 min-width:auto，不置 0 则 nowrap 的标题撑住不缩，省略号永远不生效 */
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

.app-card__tags :deep(.ant-tag) {
  margin: 0;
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

  .hero__action :deep(.ant-btn) {
    width: 100%;
  }

  /* minmax(0, 1fr) 而非 1fr：轨道默认最小宽度是内容最小宽度，
     竞赛名较长时会把卡片撑出视口（390 视口下溢 27px） */
  .grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .toolbar__search,
  .toolbar__select {
    width: 100%;
    max-width: none;
    flex: 1 1 100%;
  }
}
</style>
