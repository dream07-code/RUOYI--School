<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Alert,
  Button,
  Card,
  Dropdown,
  InputSearch,
  Menu,
  MenuItem,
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
  AuditOutlined,
  CheckOutlined,
  ClockCircleOutlined,
  CloseOutlined,
  DownloadOutlined,
  DownOutlined,
  EyeOutlined,
  SafetyCertificateOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'

import * as auditApi from '@/api/audit'
import * as baseData from '@/api/baseData'
import * as catalog from '@/api/catalog'
import { exportAffairs, exportAffairsAcademicSummary, exportAffairsSummary } from '@/api/export'
import { ApiError } from '@/api/http'
import AiReasonList from '@/components/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/ApplicationDetailDrawer.vue'
import type {
  AiOverall,
  ApplicationState,
  AuditAction,
  AuditQueueItem,
  AuditQueueQuery,
  AuditStats,
  College,
  Option,
  Semester,
} from '@/types/api'
import { aiColor, formatCredit, formatDateTime, stateColor } from '@/utils/application'

const loading = ref(false)
const rows = ref<AuditQueueItem[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref<Semester[]>([])
const colleges = ref<College[]>([])
const competitionTypes = ref<Option[]>([])
const stats = ref<AuditStats | null>(null)

const filters = reactive({
  semesterId: undefined as number | undefined,
  /** 队列默认只看「待学生处终审」；ALL 回看全校历史 */
  state: 'STUDENT_AFFAIRS_PENDING' as ApplicationState | 'ALL',
  aiOverall: '' as AiOverall | '',
  keyword: '',
  collegeId: undefined as number | undefined,
  competitionType: undefined as string | undefined,
})

const selected = ref<number[]>([])
const rowSelection = computed(() => ({
  selectedRowKeys: selected.value,
  /** 已终审的记录是终态（spec/04-state-machine.md §4-4），不再参与批量审批 */
  getCheckboxProps: (row: AuditQueueItem) => ({
    disabled: row.state !== 'STUDENT_AFFAIRS_PENDING',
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

const drawerOpen = ref(false)
const detailId = ref<number | null>(null)
const drawerRef = ref<InstanceType<typeof ApplicationDetailDrawer> | null>(null)

const STATE_OPTIONS = [
  { value: 'STUDENT_AFFAIRS_PENDING', label: '待终审' },
  { value: 'FINAL_APPROVED', label: '已认定' },
  { value: 'FINAL_REJECTED', label: '最终未通过' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'ALL', label: '全部' },
]

const AI_OPTIONS = [
  { value: '', label: '全部 AI 结论' },
  { value: 'ANOMALY', label: 'AI 异常' },
  { value: 'NORMAL', label: 'AI 正常' },
  { value: 'SYSTEM_ERROR', label: 'AI 系统错误' },
]

const collegeOptions = computed(() =>
  colleges.value.map((c) => ({ value: c.id, label: c.name })),
)

const columns: TableColumnsType = [
  { title: '申报人', key: 'student', width: 160, fixed: 'left' },
  { title: '学院 / 班级', key: 'college', width: 210 },
  { title: '申报项目', key: 'competition', width: 240 },
  { title: '级别 / 获奖', key: 'award', width: 160 },
  { title: '认定学分', key: 'credit', width: 130 },
  { title: 'AI 审核', key: 'ai', width: 110 },
  { title: '提交时间', key: 'submittedAt', width: 150 },
  { title: '状态', key: 'state', width: 130 },
  { title: '操作', key: 'action', width: 150, fixed: 'right' },
]

const pagination = computed<TablePaginationConfig>(() => ({
  current: page.value,
  pageSize: size.value,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

const auditTargets = computed(() => rows.value.filter((row) => auditIds.value.includes(row.id)))

const auditTitle = computed(() => {
  const verb = auditAction.value === 'PASS' ? '认定' : '驳回'
  return auditIds.value.length > 1
    ? `批量${verb} ${auditIds.value.length} 条申报`
    : `确认${verb}该申报`
})

const emptyStats: AuditStats = {
  total: 0,
  aiAnomaly: 0,
  pending: 0,
  reviewed: 0,
  passed: 0,
  rejected: 0,
}

const currentStats = computed(() => stats.value ?? emptyStats)

/** 已认定率 = 认定通过 / 已终审，衡量终审推进情况 */
const approvedRate = computed(() => {
  const { total: t, passed } = currentStats.value
  return t > 0 ? Math.round((passed / t) * 1000) / 10 : 0
})

/** 当前是否处于「认定清单公示」视图（SPEC 5.4 交付 4） */
const publicView = computed(() => filters.state === 'FINAL_APPROVED')

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

/**
 * 导出（SPEC 5.9.2）：各导出选项共用同一个按钮和 loading。
 */
const exporting = ref(false)

async function onExport(run: (semesterId?: number) => Promise<void>): Promise<void> {
  exporting.value = true
  try {
    await run(filters.semesterId)
    message.success('导出已开始，请留意浏览器下载')
  } catch (e) {
    message.error(errText(e))
  } finally {
    exporting.value = false
  }
}

function baseParams(): AuditQueueQuery {
  return {
    state: filters.state,
    aiOverall: filters.aiOverall,
    semesterId: filters.semesterId,
    keyword: filters.keyword.trim() || undefined,
    collegeId: filters.collegeId,
    competitionType: filters.competitionType,
  }
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const result = await auditApi.affairsQueue({
      ...baseParams(),
      page: page.value,
      size: size.value,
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

/** 统计始终按「全校 + 选定学期」的全量口径取，不受列表筛选影响 */
async function loadOverview(): Promise<void> {
  try {
    stats.value = await auditApi.affairsStats(filters.semesterId)
  } catch (e) {
    message.error(errText(e))
  }
}

async function refresh(): Promise<void> {
  await Promise.all([load(), loadOverview()])
}

/** 只重查列表：筛选变化不影响统计口径，省一次往返 */
function search(): void {
  page.value = 1
  void load()
}

function searchAll(): void {
  page.value = 1
  void refresh()
}

function resetFilters(): void {
  filters.state = 'STUDENT_AFFAIRS_PENDING'
  filters.aiOverall = ''
  filters.keyword = ''
  filters.collegeId = undefined
  filters.competitionType = undefined
  searchAll()
}

/** 认定清单公示：同一列表切到「已认定」视图，按学院 / 学期（批次）即可导出式核对 */
function showPublicList(): void {
  filters.state = 'FINAL_APPROVED'
  filters.aiOverall = ''
  page.value = 1
  void load()
}

async function loadSemesters(): Promise<void> {
  try {
    // 列表按开始时间倒序，[0] 即最近一个学期
    semesters.value = await catalog.listSemesterOptions()
    // 后端的 current 是「进行中且覆盖当天」，学期一经学院确认锁定即为 false；
    // 此时退回最近一个学期——终审的对象正是刚锁定推送过来的那批数据
    const target = semesters.value.find((s) => s.current) ?? semesters.value[0]
    if (target) {
      filters.semesterId = target.id
    }
  } catch (e) {
    message.error(errText(e))
  }
}

async function loadOptions(): Promise<void> {
  try {
    const [c, t] = await Promise.all([
      baseData.listColleges(),
      catalog.listProjectTypeOptions(true),
    ])
    colleges.value = c
    competitionTypes.value = t
  } catch (e) {
    message.error(errText(e))
  }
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
    const result = await auditApi.affairsBatch({
      action: auditAction.value,
      ids: auditIds.value,
      remark: auditRemark.value.trim() || undefined,
    })
    const verb = auditAction.value === 'PASS' ? '认定' : '驳回'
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

/** Table 的 rowClassName 签名收 Record<string, unknown>，不能直接接 AuditQueueItem */
function rowClassName(row: Record<string, unknown>): string {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await Promise.all([loadSemesters(), loadOptions()])
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <!-- 顶部：全校终审概览 -->
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">学生处 · 最终认定</div>
        <h2 class="hero__title">全校学分认定终审</h2>
        <div class="hero__meta">
          <span>各学院锁定推送的申报在此完成终审</span>
          <Tag v-if="semesters.length" color="purple" class="hero__tag">
            {{ semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期' }}
          </Tag>
        </div>
      </div>

      <div class="hero__action">
        <Button size="large" :disabled="publicView" @click="showPublicList">
          <template #icon><EyeOutlined /></template>
          {{ publicView ? '认定清单公示中' : '查看认定清单' }}
        </Button>
        <!-- 默认是 hover 触发：触屏设备上点不开，导出入口会变成死按钮 -->
        <Dropdown placement="bottomRight" :trigger="['click']">
          <Button size="large" :loading="exporting">
            <template #icon><DownloadOutlined /></template>
            导出
            <DownOutlined />
          </Button>
          <template #overlay>
            <Menu>
              <MenuItem key="academic-summary" @click="onExport(exportAffairsAcademicSummary)">
                学年学分认定信息汇总表（Excel）
              </MenuItem>
              <MenuItem key="detail" @click="onExport(exportAffairs)">全校明细（含学院）</MenuItem>
              <MenuItem key="summary" @click="onExport(exportAffairsSummary)">
                学院汇总（学生数 / 记录数 / 总学分）
              </MenuItem>
            </Menu>
          </template>
        </Dropdown>
      </div>
    </section>

    <Alert
      v-if="publicView"
      class="notice"
      type="success"
      show-icon
      :message="`认定清单公示视图：共 ${total} 条已认定申报，可按学院或学期（批次）核对。`"
    />
    <Alert
      v-else-if="currentStats.pending > 0"
      class="notice"
      type="info"
      show-icon
      :message="`全校还有 ${currentStats.pending} 条申报待终审。`"
    />

    <!-- 统计卡片 -->
    <section class="stats">
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--purple"><AuditOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.total }}</div>
            <div class="stats__label">全校申报总数</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--orange"><ClockCircleOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.pending }}</div>
            <div class="stats__label">待终审</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--red"><WarningOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.aiAnomaly }}</div>
            <div class="stats__label">AI 异常</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--green"><CheckOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.passed }}</div>
            <div class="stats__label">认定通过</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--grey"><CloseOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.rejected }}</div>
            <div class="stats__label">最终不通过</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--cyan"><SafetyCertificateOutlined /></div>
          <div>
            <div class="stats__value">{{ approvedRate }}%</div>
            <div class="stats__label">
              认定率（{{ currentStats.passed }}/{{ currentStats.total }}）
            </div>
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
          v-model:value="filters.collegeId"
          :options="collegeOptions"
          placeholder="学院"
          allow-clear
          show-search
          option-filter-prop="label"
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
          v-model:value="filters.competitionType"
          :options="competitionTypes.map((o) => ({ value: o.value, label: o.label }))"
          placeholder="项目类型"
          allow-clear
          class="toolbar__select"
          @change="search"
        />
        <Select
          v-if="semesters.length > 1"
          v-model:value="filters.semesterId"
          :options="semesters.map((s) => ({ value: s.id, label: s.name }))"
          placeholder="学期 / 批次"
          allow-clear
          class="toolbar__select"
          @change="searchAll"
        />
        <Button @click="resetFilters">重置</Button>
      </div>
    </Card>

    <Card class="table-card" :bordered="false">
      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        :row-selection="rowSelection"
        :scroll="{ x: 1280 }"
        :row-class-name="rowClassName"
        row-key="id"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'student'">
            <div class="cell__primary">{{ record.studentName ?? '—' }}</div>
            <div class="cell__sub">{{ record.studentNo }}</div>
          </template>

          <template v-else-if="column.key === 'college'">
            <div class="cell__primary">{{ record.collegeName ?? '—' }}</div>
            <div class="cell__sub">{{ record.className ?? '' }}</div>
          </template>

          <template v-else-if="column.key === 'competition'">
            <div class="cell__primary cell__primary--wrap">{{ record.competitionName }}</div>
            <div class="cell__sub">{{ record.competitionType }}</div>
          </template>

          <template v-else-if="column.key === 'award'">
            <div class="cell__primary">{{ record.awardLevel }}</div>
            <div class="cell__sub">{{ record.competitionLevel }} · {{ record.position }}</div>
          </template>

          <template v-else-if="column.key === 'credit'">
            <span v-if="record.state === 'FINAL_APPROVED' && record.finalCredit != null" class="cell__credit">
              {{ formatCredit(record.finalCredit) }}
            </span>
            <span v-else>—</span>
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

          <template v-else-if="column.key === 'submittedAt'">
            <span class="cell__sub">{{ formatDateTime(record.submittedAt) }}</span>
          </template>

          <template v-else-if="column.key === 'state'">
            <Tag :color="stateColor(record.state)">{{ record.stateText ?? record.state }}</Tag>
          </template>

          <template v-else-if="column.key === 'action'">
            <Space :size="0">
              <Button type="link" size="small" @click="openDetail(record.id)">详情</Button>
              <template v-if="record.state === 'STUDENT_AFFAIRS_PENDING'">
                <Button
                  type="link"
                  size="small"
                  class="link--pass"
                  @click="askAudit('PASS', [record.id])"
                >
                  认定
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
            批量认定
          </Button>
          <Button danger @click="askAudit('REJECT', selected)">
            <template #icon><CloseOutlined /></template>
            批量驳回
          </Button>
          <Button type="text" @click="selected = []">取消选择</Button>
        </Space>
      </div>
    </transition>

    <!-- 二次确认：认定 / 驳回共用 -->
    <Modal
      v-model:open="auditOpen"
      :title="auditTitle"
      :ok-text="auditAction === 'PASS' ? '确认认定' : '确认驳回'"
      cancel-text="再想想"
      :ok-type="auditAction === 'PASS' ? 'primary' : 'danger'"
      :confirm-loading="auditing"
      @ok="confirmAudit"
    >
      <p v-if="auditAction === 'PASS'" class="audit__hint">
        确认后，系统按同一赛事同一赛季的最高获奖级别和成员次数限制核算学分。审核结论提交后不可改判。
      </p>
      <p v-else class="audit__hint">
        驳回后该申报为最终不通过并进入终态，学生不可重提，学院也无法再改判。
      </p>

      <Alert
        v-if="auditAction === 'REJECT'"
        class="audit__warn"
        type="warning"
        show-icon
        message="学生处驳回会覆盖学院的通过结论，审核链会记录本次推翻关系。"
      />

      <ul class="audit__list">
        <li v-for="row in auditTargets.slice(0, 5)" :key="row.id">
          <span class="audit__list-name">{{ row.studentName }}</span>
          <span class="audit__list-comp">{{ row.competitionName }}</span>
        </li>
        <li v-if="auditIds.length > 5" class="audit__list-more">等共 {{ auditIds.length }} 条</li>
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

    <!-- 详情抽屉：可直接终审 -->
    <ApplicationDetailDrawer
      ref="drawerRef"
      v-model:open="drawerOpen"
      :application-id="detailId"
      show-applicant
    >
      <template #actions="{ detail }">
        <Space v-if="detail.application.state === 'STUDENT_AFFAIRS_PENDING'">
          <Button danger @click="askAudit('REJECT', [detail.application.id])">
            <template #icon><CloseOutlined /></template>
            驳回
          </Button>
          <Button type="primary" @click="askAudit('PASS', [detail.application.id])">
            <template #icon><CheckOutlined /></template>
            认定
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
  background: linear-gradient(120deg, #22075e 0%, #531dab 55%, #722ed1 100%);
  box-shadow: 0 6px 18px rgb(34 7 94 / 24%);
}

.hero__main {
  flex: 1;
  min-width: 0;
}

.hero__action {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 12px;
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
  grid-template-columns: repeat(6, minmax(0, 1fr));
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
  gap: 12px;
}

.stats__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  font-size: 18px;
}

.stats__icon--purple {
  color: #531dab;
  background: #f9f0ff;
}

.stats__icon--orange {
  color: #d46b08;
  background: #fff7e6;
}

.stats__icon--red {
  color: #cf1322;
  background: #fff1f0;
}

.stats__icon--green {
  color: #389e0d;
  background: #f6ffed;
}

.stats__icon--grey {
  color: rgb(0 0 0 / 55%);
  background: #fafafa;
}

.stats__icon--cyan {
  color: #08979c;
  background: #e6fffb;
}

.stats__value {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.2;
}

.stats__label {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
  white-space: nowrap;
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
  flex: 1 1 240px;
  max-width: 320px;
}

.toolbar__select {
  width: 150px;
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

.cell__credit {
  font-weight: 600;
  color: #389e0d;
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
  border: 1px solid #f9f0ff;
  border-radius: 10px;
  box-shadow: 0 -4px 16px rgb(0 0 0 / 8%);
}

.batch-bar__text {
  font-size: 14px;
  color: rgb(0 0 0 / 65%);
}

.batch-bar__text strong {
  font-size: 18px;
  color: #531dab;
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

.audit__warn {
  margin-bottom: 12px;
  border-radius: 8px;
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
  flex: 0 0 auto;
  color: rgb(0 0 0 / 65%);
}

.audit__list-comp {
  color: rgb(0 0 0 / 88%);
  text-align: right;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.audit__list-more {
  justify-content: flex-end;
  color: rgb(0 0 0 / 45%);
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

@media (max-width: 1400px) {
  .stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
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
    flex: 1 1 100%;
    width: 100%;
    max-width: none;
  }

  .batch-bar {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
