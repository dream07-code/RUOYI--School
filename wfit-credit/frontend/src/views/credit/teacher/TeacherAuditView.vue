<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Alert,
  Button,
  Card,
  InputSearch,
  Modal,
  Select,
  Space,
  Table,
  Tag,
  Textarea,
  Tooltip,
  message,
  type TableColumnsType,
  type TablePaginationConfig,
} from 'ant-design-vue'
import {
  CheckOutlined,
  ClockCircleOutlined,
  CloseOutlined,
  CloudUploadOutlined,
  ReloadOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'

import * as auditApi from '@/api/audit'
import * as catalog from '@/api/catalog'
import { ApiError } from '@/api/http'
import AiReasonList from '@/components/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/ApplicationDetailDrawer.vue'
import type {
  AiOverall,
  ApplicationState,
  AuditAction,
  AuditQueueItem,
  Semester,
} from '@/types/api'
import { aiColor, formatDateTime, stateColor } from '@/utils/application'

const loading = ref(false)
const rows = ref<AuditQueueItem[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref<Semester[]>([])
const filters = reactive({
  semesterId: undefined as number | undefined,
  /** 默认只看「待我处理」；ALL 回看本班历史 */
  state: 'TEACHER_PENDING' as ApplicationState | 'ALL',
  aiOverall: '' as AiOverall | '',
  keyword: '',
})

/** 只统计批量操作真正能生效的行：非待审态选中也审不动 */
const pendingCount = ref(0)
const anomalyCount = ref(0)
const passedCount = ref(0)

const selected = ref<number[]>([])
const rowSelection = computed(() => ({
  selectedRowKeys: selected.value,
  /** 已审核的记录不再参与批量，避免用户误以为能改判 */
  getCheckboxProps: (row: AuditQueueItem) => ({
    disabled: row.state !== 'TEACHER_PENDING',
  }),
  onChange: (keys: (string | number)[]) => {
    selected.value = keys.map(Number)
  },
}))

const auditOpen = ref(false)
const auditAction = ref<AuditAction>('PASS')
const auditIds = ref<number[]>([])
const auditRemark = ref('')
const auditing = ref(false)

const submitOpen = ref(false)
const submitting = ref(false)

const drawerOpen = ref(false)
const detailId = ref<number | null>(null)
const drawerRef = ref<InstanceType<typeof ApplicationDetailDrawer> | null>(null)

const STATE_OPTIONS = [
  { value: 'TEACHER_PENDING', label: '待我处理' },
  { value: 'TEACHER_PASSED', label: '我已通过' },
  { value: 'COLLEGE_PENDING', label: '已提交学院' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'ALL', label: '全部' },
]

const AI_OPTIONS = [
  { value: '', label: '全部 AI 结论' },
  { value: 'ANOMALY', label: 'AI 异常' },
  { value: 'NORMAL', label: 'AI 正常' },
  { value: 'SYSTEM_ERROR', label: 'AI 系统错误' },
]

const columns: TableColumnsType = [
  { title: '申报人', key: 'student', width: 150, fixed: 'left' },
  { title: '申报项目', key: 'competition', width: 260 },
  { title: '级别 / 获奖', key: 'award', width: 170 },
  { title: 'AI 审核', key: 'ai', width: 110 },
  { title: '材料', key: 'attachment', width: 80 },
  { title: '提交时间', key: 'submittedAt', width: 150 },
  { title: '状态', key: 'state', width: 120 },
  { title: '操作', key: 'action', width: 140, fixed: 'right' },
]

const pagination = computed<TablePaginationConfig>(() => ({
  current: page.value,
  pageSize: size.value,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

const auditTargets = computed(() =>
  rows.value.filter((row) => auditIds.value.includes(row.id)),
)

const auditTitle = computed(() => {
  const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
  return auditIds.value.length > 1
    ? `批量${verb} ${auditIds.value.length} 条申报`
    : `确认${verb}该申报`
})

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const result = await auditApi.teacherQueue({
      page: page.value,
      size: size.value,
      state: filters.state,
      aiOverall: filters.aiOverall,
      semesterId: filters.semesterId,
      keyword: filters.keyword.trim() || undefined,
    })
    rows.value = result.list
    total.value = result.total
    // 翻页或筛选后原选中项可能已不在本页，清空避免误操作
    selected.value = []
  } catch (e) {
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

/** 顶部统计：单独取 total 而不是数当前页，翻页时数字才不会跳 */
async function loadStats(): Promise<void> {
  const base = { semesterId: filters.semesterId, keyword: filters.keyword.trim() || undefined }
  try {
    const [pending, anomaly, passed] = await Promise.all([
      auditApi.teacherQueue({ ...base, state: 'TEACHER_PENDING', size: 1 }),
      auditApi.teacherQueue({ ...base, state: 'TEACHER_PENDING', aiOverall: 'ANOMALY', size: 1 }),
      auditApi.teacherQueue({ ...base, state: 'TEACHER_PASSED', size: 1 }),
    ])
    pendingCount.value = pending.total
    anomalyCount.value = anomaly.total
    passedCount.value = passed.total
  } catch (e) {
    message.error(errText(e))
  }
}

async function refresh(): Promise<void> {
  await Promise.all([load(), loadStats()])
}

async function loadSemesters(): Promise<void> {
  try {
    // 走 options 版接口：GET /api/semesters 是学生处/系统管理员的基础数据维护入口，
    // 审核角色访问会拿到 40303
    semesters.value = await catalog.listSemesterOptions()
    const current = semesters.value.find((s) => s.current)
    if (current) {
      filters.semesterId = current.id
    }
  } catch (e) {
    message.error(errText(e))
  }
}

function search(): void {
  page.value = 1
  void refresh()
}

function onTableChange(pag: TablePaginationConfig): void {
  page.value = pag.current ?? 1
  size.value = pag.pageSize ?? 10
  void load()
}

function openDetail(id: number): void {
  detailId.value = id
  drawerOpen.value = true
}

function askAudit(action: AuditAction, ids: number[]): void {
  if (ids.length === 0) {
    return
  }
  auditAction.value = action
  auditIds.value = ids
  auditRemark.value = ''
  auditOpen.value = true
}

async function confirmAudit(): Promise<void> {
  auditing.value = true
  try {
    const result = await auditApi.teacherBatch({
      action: auditAction.value,
      ids: auditIds.value,
      remark: auditRemark.value.trim() || undefined,
    })
    const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
    if (result.failed.length === 0) {
      message.success(`已${verb} ${result.succeeded} 条申报`)
    } else if (result.succeeded === 0) {
      // 逐条隔离：全部失败时把第一条原因摆出来，通常就够解释了
      message.error(`${verb}失败：${result.failed[0].message}`)
    } else {
      message.warning(
        `已${verb} ${result.succeeded} 条，${result.failed.length} 条未处理（${result.failed[0].message}）`,
      )
    }
    auditOpen.value = false
    selected.value = []
    await refresh()
    await drawerRef.value?.reload()
  } catch (e) {
    message.error(errText(e))
  } finally {
    auditing.value = false
  }
}

async function confirmSubmit(): Promise<void> {
  submitting.value = true
  try {
    const count = await auditApi.teacherSubmit(filters.semesterId)
    message.success(`已提交至学院，共推送 ${count} 条申报`)
    submitOpen.value = false
    await refresh()
  } catch (e) {
    // 40903：仍有未审核记录，后端消息里已列出是哪几条
    message.error(errText(e))
  } finally {
    submitting.value = false
  }
}

const submitBlocked = computed(() => pendingCount.value > 0)

/** Table 的 rowClassName 签名收 Record<string, any>，不能直接接 AuditQueueItem */
function rowClassName(row: Record<string, unknown>): string {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await loadSemesters()
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <!-- 顶部：本班审核概览 -->
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">班主任审核</div>
        <h2 class="hero__title">本班申报审核</h2>
        <div class="hero__meta">
          <span>仅显示您所带班级的申报数据</span>
          <Tag v-if="semesters.length" color="blue" class="hero__tag">
            {{
              semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期'
            }}
          </Tag>
        </div>
      </div>

      <div class="hero__action">
        <Tooltip
          :title="submitBlocked ? '本班仍有未审核记录，需全部处理完毕才能提交' : ''"
        >
          <Button
            type="primary"
            size="large"
            :disabled="submitBlocked"
            @click="submitOpen = true"
          >
            <template #icon><CloudUploadOutlined /></template>
            提交至学院
          </Button>
        </Tooltip>
      </div>
    </section>

    <Alert
      v-if="submitBlocked"
      class="notice"
      type="info"
      show-icon
      :message="`本班还有 ${pendingCount} 条申报待审核，全部处理完毕后方可提交至学院。`"
    />

    <!-- 统计卡片 -->
    <section class="stats">
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--blue"><ClockCircleOutlined /></div>
          <div>
            <div class="stats__value">{{ pendingCount }}</div>
            <div class="stats__label">待我处理</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--red"><WarningOutlined /></div>
          <div>
            <div class="stats__value">{{ anomalyCount }}</div>
            <div class="stats__label">其中 AI 异常</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--green"><CheckOutlined /></div>
          <div>
            <div class="stats__value">{{ passedCount }}</div>
            <div class="stats__label">我已通过</div>
          </div>
        </div>
      </Card>
    </section>

    <!-- 筛选 -->
    <Card class="toolbar" :bordered="false">
      <div class="toolbar__inner">
        <InputSearch
          v-model:value="filters.keyword"
          placeholder="搜索竞赛名称 / 学生姓名 / 学号"
          allow-clear
          class="toolbar__search"
          @search="search"
        />
        <Select
          v-model:value="filters.state"
          :options="STATE_OPTIONS"
          class="toolbar__select"
          @change="search"
        />
        <Select
          v-model:value="filters.aiOverall"
          :options="AI_OPTIONS"
          class="toolbar__select"
          @change="search"
        />
        <Select
          v-if="semesters.length > 1"
          v-model:value="filters.semesterId"
          :options="semesters.map((s) => ({ value: s.id, label: s.name }))"
          placeholder="学期"
          allow-clear
          class="toolbar__select"
          @change="search"
        />
        <Button @click="refresh">
          <template #icon><ReloadOutlined /></template>
          刷新
        </Button>
      </div>
    </Card>

    <Card class="table-card" :bordered="false">
      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        :row-selection="rowSelection"
        :scroll="{ x: 1100 }"
        :row-class-name="rowClassName"
        row-key="id"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'student'">
            <div class="cell__primary">{{ record.studentName ?? '—' }}</div>
            <div class="cell__sub">{{ record.studentNo }}</div>
          </template>

          <template v-else-if="column.key === 'competition'">
            <div class="cell__primary cell__primary--wrap">{{ record.competitionName }}</div>
            <div class="cell__sub">{{ record.competitionType }}</div>
          </template>

          <template v-else-if="column.key === 'award'">
            <div class="cell__primary">{{ record.awardLevel }}</div>
            <div class="cell__sub">{{ record.competitionLevel }} · {{ record.position }}</div>
          </template>


          <template v-else-if="column.key === 'ai'">
            <Tooltip v-if="record.aiReasons">
              <template #title><AiReasonList :reasons="record.aiReasons" /></template>
              <Tag :color="aiColor(record.aiOverall)">
                {{ record.aiOverallText ?? '待审核' }}
              </Tag>
            </Tooltip>
            <Tag v-else :color="aiColor(record.aiOverall)">待审核</Tag>
          </template>

          <template v-else-if="column.key === 'attachment'">
            <span class="cell__sub">{{ record.attachmentCount }} 份</span>
          </template>

          <template v-else-if="column.key === 'submittedAt'">
            <span class="cell__sub">{{ formatDateTime(record.submittedAt) }}</span>
          </template>

          <template v-else-if="column.key === 'state'">
            <Tag :color="stateColor(record.state)">{{ record.stateText ?? record.state }}</Tag>
          </template>

          <template v-else-if="column.key === 'action'">
            <Space :size="0">
              <Button type="link" size="small" @click="openDetail(record.id)">详情</Button>
              <template v-if="record.state === 'TEACHER_PENDING'">
                <Button
                  type="link"
                  size="small"
                  class="link--pass"
                  @click="askAudit('PASS', [record.id])"
                >
                  通过
                </Button>
                <Button
                  type="link"
                  size="small"
                  danger
                  @click="askAudit('REJECT', [record.id])"
                >
                  驳回
                </Button>
              </template>
            </Space>
          </template>
        </template>
      </Table>
    </Card>

    <!-- 批量操作条：选中后才出现 -->
    <transition name="slide-up">
      <div v-if="selected.length" class="batch-bar">
        <span class="batch-bar__text">已选 <strong>{{ selected.length }}</strong> 条</span>
        <Space>
          <Button type="primary" @click="askAudit('PASS', selected)">
            <template #icon><CheckOutlined /></template>
            批量通过
          </Button>
          <Button danger @click="askAudit('REJECT', selected)">
            <template #icon><CloseOutlined /></template>
            批量驳回
          </Button>
          <Button type="text" @click="selected = []">取消选择</Button>
        </Space>
      </div>
    </transition>

    <!-- 二次确认：通过/驳回共用 -->
    <Modal
      v-model:open="auditOpen"
      :title="auditTitle"
      :ok-text="auditAction === 'PASS' ? '确认通过' : '确认驳回'"
      cancel-text="再想想"
      :ok-type="auditAction === 'PASS' ? 'primary' : 'danger'"
      :confirm-loading="auditing"
      @ok="confirmAudit"
    >
      <p class="audit__hint">
        {{
          auditAction === 'PASS'
            ? '通过后该记录将进入学院审核环节。'
            : '驳回后学生可修改材料重新提交，本次审核意见将展示给学生。'
        }}
      </p>

      <ul class="audit__list">
        <li v-for="row in auditTargets.slice(0, 5)" :key="row.id">
          <span class="audit__list-name">{{ row.studentName }}</span>
          <span class="audit__list-comp">{{ row.competitionName }}</span>
        </li>
        <li v-if="auditIds.length > 5" class="audit__list-more">
          等共 {{ auditIds.length }} 条
        </li>
      </ul>

      <Textarea
        v-if="auditAction === 'REJECT'"
        v-model:value="auditRemark"
        :rows="3"
        :maxlength="500"
        show-count
        placeholder="驳回原因（选填，但建议填写便于学生理解）"
        class="audit__remark"
      />
    </Modal>

    <!-- 提交至学院 -->
    <Modal
      v-model:open="submitOpen"
      title="提交本班审核结果至学院"
      ok-text="确认提交"
      cancel-text="取消"
      :confirm-loading="submitting"
      @ok="confirmSubmit"
    >
      <p class="audit__hint">
        提交后本班已通过的
        <strong>{{ passedCount }}</strong>
        条申报将推送给学院审核；已驳回的记录不会被推送。提交后不可再回改。
      </p>
    </Modal>

    <!-- 详情抽屉：审核角色额外看到申报人归属，并可直接审核 -->
    <ApplicationDetailDrawer
      ref="drawerRef"
      v-model:open="drawerOpen"
      :application-id="detailId"
      show-applicant
    >
      <template #actions="{ detail }">
        <Space v-if="detail.application.state === 'TEACHER_PENDING'">
          <Button danger @click="askAudit('REJECT', [detail.application.id])">
            <template #icon><CloseOutlined /></template>
            驳回
          </Button>
          <Button type="primary" @click="askAudit('PASS', [detail.application.id])">
            <template #icon><CheckOutlined /></template>
            通过
          </Button>
        </Space>
        <span v-else class="audit__done">
          该申报已{{ detail.application.stateText }}，无需再次审核
        </span>
      </template>
    </ApplicationDetailDrawer>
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
  background: linear-gradient(120deg, #0958d9 0%, #1677ff 55%, #4096ff 100%);
  box-shadow: 0 6px 18px rgb(9 88 217 / 22%);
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

.notice {
  margin-top: 16px;
  border-radius: 10px;
}

.stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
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

.stats__icon--red {
  color: #cf1322;
  background: #fff1f0;
}

.stats__icon--green {
  color: #389e0d;
  background: #f6ffed;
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

.toolbar,
.table-card {
  border-radius: 10px;
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%);
}

.toolbar {
  margin-bottom: 16px;
}

.toolbar__inner {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.toolbar__search {
  flex: 1 1 260px;
  max-width: 380px;
}

.toolbar__select {
  width: 160px;
}

.cell__primary {
  font-weight: 500;
  color: rgb(0 0 0 / 88%);
}

.cell__primary--wrap {
  white-space: normal;
}

.cell__sub {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.link--pass {
  color: #389e0d;
}

.batch-bar {
  position: sticky;
  bottom: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding: 12px 20px;
  background: #fff;
  border: 1px solid #e6f4ff;
  border-radius: 10px;
  box-shadow: 0 -4px 16px rgb(0 0 0 / 8%);
}

.batch-bar__text {
  font-size: 14px;
  color: rgb(0 0 0 / 65%);
}

.batch-bar__text strong {
  font-size: 18px;
  color: #1677ff;
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition:
    opacity 0.2s,
    transform 0.2s;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

.audit__hint {
  font-size: 13px;
  color: rgb(0 0 0 / 65%);
}

.audit__list {
  margin: 12px 0 0;
  padding: 10px 12px;
  list-style: none;
  background: #fafafa;
  border-radius: 8px;
  max-height: 180px;
  overflow: auto;
}

.audit__list li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
  line-height: 1.9;
}

.audit__list-name {
  color: rgb(0 0 0 / 65%);
  flex: 0 0 auto;
}

.audit__list-comp {
  color: rgb(0 0 0 / 88%);
  text-align: right;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.audit__list-more {
  color: rgb(0 0 0 / 45%);
  justify-content: flex-end;
}

.audit__remark {
  margin-top: 12px;
}

.audit__done {
  font-size: 13px;
  color: rgb(0 0 0 / 45%);
}

/* AI 异常行左侧红条，配合后端「异常置顶」让人一眼看到 */
.table-card :deep(.row-anomaly) > td:first-child {
  box-shadow: inset 3px 0 0 #ff4d4f;
}

.table-card :deep(.row-anomaly) {
  background: #fff1f022;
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

  .hero__action {
    width: 100%;
  }

  .hero__action :deep(.ant-btn) {
    width: 100%;
  }

  .stats {
    grid-template-columns: minmax(0, 1fr);
  }

  .toolbar__search,
  .toolbar__select {
    width: 100%;
    max-width: none;
    flex: 1 1 100%;
  }

  .batch-bar {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
