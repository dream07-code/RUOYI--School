<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Alert,
  Button,
  Card,
  Empty,
  InputSearch,
  Modal,
  Progress,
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
  ApartmentOutlined,
  CheckOutlined,
  ClockCircleOutlined,
  CloseOutlined,
  DownloadOutlined,
  LockOutlined,
  ReloadOutlined,
  SafetyCertificateOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'

import * as auditApi from '@/api/audit'
import * as catalog from '@/api/catalog'
import { exportCollege } from '@/api/export'
import { ApiError } from '@/api/http'
import AiReasonList from '@/components/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/ApplicationDetailDrawer.vue'
import type {
  AiOverall,
  ApplicationState,
  AuditAction,
  AuditQueueItem,
  AuditQueueQuery,
  ClassProgress,
  AuditStats,
  Option,
  Semester,
} from '@/types/api'
import { aiColor, formatDateTime, stateColor } from '@/utils/application'

/**
 * 异常 / 不通过记录专项页复用本组件（路由 props 注入）：
 * 同一套列表 + 审核动作，只把数据源换成 /college/anomalies 并锁定筛选条件。
 */
const props = withDefaults(defineProps<{ abnormalOnly?: boolean }>(), { abnormalOnly: false })

const loading = ref(false)
const rows = ref<AuditQueueItem[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref<Semester[]>([])
const progress = ref<ClassProgress[]>([])
const stats = ref<AuditStats | null>(null)
const competitionTypes = ref<Option[]>([])

const filters = reactive({
  semesterId: undefined as number | undefined,
  /**
   * 队列默认只看「待学院处理」；ALL 回看本院历史。
   * 异常专项页看的是跨状态的问题数据（AI 异常多在链路早期，不通过记录已落在
   * REJECTED），任何单一状态都会漏掉另一半，故默认不限。
   */
  state: (props.abnormalOnly ? 'ALL' : 'COLLEGE_PENDING') as ApplicationState | 'ALL',
  aiOverall: '' as AiOverall | '',
  keyword: '',
  classId: undefined as number | undefined,
  grade: undefined as string | undefined,
  competitionType: undefined as string | undefined,
})

const gradeOptions = computed(() => {
  const grades = [...new Set(progress.value.map((p) => p.grade))].sort()
  return grades.map((g) => ({ value: g, label: `${g} 级` }))
})

/** 班级与年级下拉直接取自本院进度数据：天然只含本院班级，不需要额外的班级接口 */
const classOptions = computed(() => {
  const seen = new Map<number, string>()
  for (const item of progress.value) {
    if (!seen.has(item.classId)) {
      seen.set(item.classId, item.className)
    }
  }
  return [...seen].map(([value, label]) => ({ value, label }))
})

const selected = ref<number[]>([])
const rowSelection = computed(() => ({
  selectedRowKeys: selected.value,
  /** 已流转出学院环节的记录不再参与批量，避免用户误以为能改判 */
  getCheckboxProps: (row: AuditQueueItem) => ({
    disabled: row.state !== 'COLLEGE_PENDING',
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

const confirmOpen = ref(false)
const confirming = ref(false)

const drawerOpen = ref(false)
const detailId = ref<number | null>(null)
const drawerRef = ref<InstanceType<typeof ApplicationDetailDrawer> | null>(null)

const STATE_OPTIONS = [
  { value: 'COLLEGE_PENDING', label: '待学院审核' },
  { value: 'COLLEGE_PASSED', label: '学院已通过' },
  { value: 'STUDENT_AFFAIRS_PENDING', label: '已推送学生处' },
  { value: 'FINAL_APPROVED', label: '已认定' },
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
  { title: '申报人', key: 'student', width: 160, fixed: 'left' },
  { title: '班级 / 年级', key: 'class', width: 190 },
  { title: '申报项目', key: 'competition', width: 250 },
  { title: '级别 / 获奖', key: 'award', width: 170 },
  { title: 'AI 审核', key: 'ai', width: 110 },
  { title: '材料', key: 'attachment', width: 80 },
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
  const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
  return auditIds.value.length > 1
    ? `批量${verb} ${auditIds.value.length} 条申报`
    : `确认${verb}该申报`
})

const missingStats = computed<AuditStats>(() => ({
  total: 0,
  aiAnomaly: 0,
  pending: 0,
  reviewed: 0,
  passed: 0,
  rejected: 0,
}))

const currentStats = computed(() => stats.value ?? missingStats.value)

const completionRate = computed(() => {
  const { total: t, reviewed } = currentStats.value
  return t > 0 ? Math.round((reviewed / t) * 1000) / 10 : 0
})

/** 当前筛选的学期对象；未指定学期（全部）时为空 */
const currentSemester = computed(() =>
  semesters.value.find((s) => s.id === filters.semesterId),
)

/**
 * 学期是否已锁定/归档。锁定期间不可变更（spec/04-state-machine.md §4-3），
 * 已经锁定过就不该再让用户点一次然后收到一句报错——入口直接关掉。
 * 学院自己无法解锁；学生处重新开启后学期回到 ACTIVE，入口会随之恢复。
 */
const semesterLocked = computed(() => {
  const status = currentSemester.value?.status
  return status !== undefined && status !== 'ACTIVE'
})

/** 待学院审核的记录：有它就不能执行学期数据确认 */
const confirmBlocked = computed(() => currentStats.value.pending > 0 || semesterLocked.value)

const confirmHint = computed(() => {
  if (currentSemester.value && semesterLocked.value) {
    return `学期「${currentSemester.value.name}」已${currentSemester.value.status === 'LOCKED' ? '锁定' : '归档'}，无需再次确认`
  }
  return confirmBlocked.value ? '本院仍有未审核记录，需全部处理完毕才能确认锁定' : ''
})

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

/**
 * 导出本院明细（SPEC 5.9.1）。按当前学期筛选导出；学期筛成「全部学期」时导出全部历史。
 * 后端按数据范围只给本院学生，前端不需要（也拿不到）传学院。
 */
const exporting = ref(false)

async function onExport(): Promise<void> {
  exporting.value = true
  try {
    await exportCollege(filters.semesterId)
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
    classId: filters.classId,
    grade: filters.grade,
    competitionType: filters.competitionType,
  }
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const params = { ...baseParams(), page: page.value, size: size.value }
    const result = props.abnormalOnly
      ? await auditApi.collegeAnomalies(params)
      : await auditApi.collegeQueue(params)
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

/** 统计与进度都不受列表筛选影响，始终按「本院 + 选定学期」的全量口径取 */
async function loadOverview(): Promise<void> {
  try {
    const [s, p] = await Promise.all([
      auditApi.collegeStats(filters.semesterId),
      auditApi.collegeProgress(filters.semesterId),
    ])
    stats.value = s
    progress.value = p
  } catch (e) {
    message.error(errText(e))
  }
}

async function refresh(): Promise<void> {
  await Promise.all([load(), loadOverview()])
}

async function loadSemesters(): Promise<void> {
  try {
    // 列表按开始时间倒序，[0] 即最近一个学期
    semesters.value = await catalog.listSemesterOptions()
    // 后端的 current 是「进行中且覆盖当天」，学期一经锁定就为 false；
    // 此时退回最近一个学期，学院看到的仍是刚处理完的那个周期（并提示已锁定）
    const target = semesters.value.find((s) => s.current) ?? semesters.value[0]
    if (target) {
      filters.semesterId = target.id
    }
  } catch (e) {
    message.error(errText(e))
  }
}

async function loadCompetitionTypes(): Promise<void> {
  try {
    competitionTypes.value = await catalog.listProjectTypeOptions(true)
  } catch (e) {
    message.error(errText(e))
  }
}

function search(): void {
  page.value = 1
  void refresh()
}

/** 只重查列表：筛选条件变化时统计/进度不变，省一次往返 */
function searchList(): void {
  page.value = 1
  void load()
}

function resetFilters(): void {
  filters.state = props.abnormalOnly ? 'ALL' : 'COLLEGE_PENDING'
  filters.aiOverall = ''
  filters.keyword = ''
  filters.classId = undefined
  filters.grade = undefined
  filters.competitionType = undefined
  search()
}

/** 点进度条上某个班级 → 直接把班级作为筛选条件 */
function filterByClass(item: ClassProgress): void {
  filters.classId = filters.classId === item.classId ? undefined : item.classId
  filters.state = 'ALL'
  search()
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
    const result = await auditApi.collegeBatch({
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

async function confirmSemester(): Promise<void> {
  confirming.value = true
  try {
    const count = await auditApi.collegeConfirmSemester(filters.semesterId)
    message.success(`学期数据已确认锁定，推送学生处 ${count} 条申报`)
    confirmOpen.value = false
    await refresh()
  } catch (e) {
    // 40903：仍有未审核记录，后端消息里已列出是哪几条
    message.error(errText(e))
  } finally {
    confirming.value = false
  }
}

/** Table 的 rowClassName 签名收 Record<string, unknown>，不能直接接 AuditQueueItem */
function rowClassName(row: Record<string, unknown>): string {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await Promise.all([loadSemesters(), loadCompetitionTypes()])
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <!-- 顶部：学院审核概览 -->
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">
          {{ abnormalOnly ? '异常 / 不通过专项' : '学院审核' }}
        </div>
        <h2 class="hero__title">
          {{ abnormalOnly ? '本院问题数据' : '本院申报审核' }}
        </h2>
        <div class="hero__meta">
          <span>
            {{
              abnormalOnly
                ? '汇总 AI 异常、系统异常与已驳回记录，便于集中复核'
                : '仅显示您所属学院的申报数据'
            }}
          </span>
          <Tag v-if="semesters.length" color="blue" class="hero__tag">
            {{ semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期' }}
          </Tag>
        </div>
      </div>

      <div v-if="!abnormalOnly" class="hero__action">
        <Button size="large" :loading="exporting" @click="onExport">
          <template #icon><DownloadOutlined /></template>
          导出本院明细
        </Button>
        <Tooltip :title="confirmHint">
          <Button
            type="primary"
            size="large"
            :disabled="confirmBlocked"
            @click="confirmOpen = true"
          >
            <template #icon><LockOutlined /></template>
            {{ semesterLocked ? '学期已锁定' : '学期数据确认' }}
          </Button>
        </Tooltip>
      </div>
    </section>

    <Alert
      v-if="!abnormalOnly && semesterLocked"
      class="notice"
      type="success"
      show-icon
      :message="`学期「${currentSemester?.name}」数据已确认锁定，本院申报已推送学生处终审，此处仅供回看。`"
    />
    <Alert
      v-else-if="!abnormalOnly && confirmBlocked"
      class="notice"
      type="info"
      show-icon
      :message="`本院还有 ${currentStats.pending} 条申报待学院审核，全部处理完毕后方可执行学期数据确认。`"
    />

    <!-- 统计卡片 -->
    <section class="stats">
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--blue"><ApartmentOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.total }}</div>
            <div class="stats__label">本院申报总数</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--orange"><ClockCircleOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.pending }}</div>
            <div class="stats__label">待学院审核</div>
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
            <div class="stats__label">学院通过</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--grey"><CloseOutlined /></div>
          <div>
            <div class="stats__value">{{ currentStats.rejected }}</div>
            <div class="stats__label">学院不通过</div>
          </div>
        </div>
      </Card>
      <Card class="stats__card" :bordered="false">
        <div class="stats__body">
          <div class="stats__icon stats__icon--cyan"><SafetyCertificateOutlined /></div>
          <div>
            <div class="stats__value">{{ completionRate }}%</div>
            <div class="stats__label">
              审核完成率（{{ currentStats.reviewed }}/{{ currentStats.total }}）
            </div>
          </div>
        </div>
      </Card>
    </section>

    <!-- 各班级审核进度 -->
    <Card class="progress-card" :bordered="false" title="各班级审核完成进度">
      <template #extra>
        <span class="progress-card__hint">点击班级可直接筛选明细</span>
      </template>
      <Empty
        v-if="progress.length === 0"
        :image="Empty.PRESENTED_IMAGE_SIMPLE"
        description="本院当期还没有申报数据"
      />
      <div v-else class="progress-list">
        <button
          v-for="item in progress"
          :key="item.classId"
          type="button"
          class="progress-item"
          :class="{ 'is-active': filters.classId === item.classId }"
          @click="filterByClass(item)"
        >
          <div class="progress-item__head">
            <span class="progress-item__name">{{ item.className }}</span>
            <span class="progress-item__grade">{{ item.grade }} 级</span>
          </div>
          <Progress
            :percent="Number(item.percent)"
            :stroke-color="item.pending > 0 ? '#1677ff' : '#52c41a'"
            size="small"
          />
          <div class="progress-item__meta">
            <span>共 {{ item.total }} 条</span>
            <span v-if="item.pending" class="progress-item__pending">
              待审 {{ item.pending }}
            </span>
            <span class="progress-item__passed">通过 {{ item.passed }}</span>
            <span v-if="item.rejected" class="progress-item__rejected">
              不通过 {{ item.rejected }}
            </span>
          </div>
        </button>
      </div>
    </Card>

    <!-- 筛选 -->
    <Card class="toolbar" :bordered="false">
      <div class="toolbar__inner">
        <InputSearch
          v-model:value="filters.keyword"
          placeholder="搜索竞赛名称 / 学生姓名 / 学号"
          allow-clear
          class="toolbar__search"
          @search="searchList"
        />
        <Select
          v-model:value="filters.state"
          :options="STATE_OPTIONS"
          class="toolbar__select"
          @change="searchList"
        />
        <Select
          v-model:value="filters.aiOverall"
          :options="AI_OPTIONS"
          class="toolbar__select"
          @change="searchList"
        />
        <Select
          v-model:value="filters.classId"
          :options="classOptions"
          placeholder="班级"
          allow-clear
          class="toolbar__select"
          @change="searchList"
        />
        <Select
          v-model:value="filters.grade"
          :options="gradeOptions"
          placeholder="年级"
          allow-clear
          class="toolbar__select toolbar__select--sm"
          @change="searchList"
        />
        <Select
          v-model:value="filters.competitionType"
          :options="competitionTypes.map((o) => ({ value: o.value, label: o.label }))"
          placeholder="项目类型"
          allow-clear
          class="toolbar__select"
          @change="searchList"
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
        <Button @click="resetFilters">重置</Button>
        <Button @click="refresh">
          <template #icon><ReloadOutlined /></template>
          刷新
        </Button>
      </div>
    </Card>

    <Card class="table-card" :bordered="false">
      <Alert
        v-if="abnormalOnly"
        class="table-card__notice"
        type="warning"
        show-icon
        :message="`共 ${total} 条问题数据（AI 异常、系统异常或已驳回）`"
      />
      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        :row-selection="rowSelection"
        :scroll="{ x: 1250 }"
        :row-class-name="rowClassName"
        row-key="id"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'student'">
            <div class="cell__primary">{{ record.studentName ?? '—' }}</div>
            <div class="cell__sub">{{ record.studentNo }}</div>
          </template>

          <template v-else-if="column.key === 'class'">
            <div class="cell__primary">{{ record.className ?? '—' }}</div>
            <div class="cell__sub">{{ record.collegeName ?? '' }}</div>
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
              <template v-if="record.state === 'COLLEGE_PENDING'">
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
            ? '通过后该记录将进入学期数据确认环节，确认锁定后推送学生处终审。'
            : '驳回后学生可修改材料重新提交，本次审核意见将展示给学生，并留痕为推翻班主任结果。'
        }}
      </p>

      <Alert
        v-if="auditAction === 'REJECT'"
        class="audit__warn"
        type="warning"
        show-icon
        message="学院驳回会覆盖班主任的通过结论，审核链会记录本次推翻关系。"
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

    <!-- 学期数据确认 -->
    <Modal
      v-model:open="confirmOpen"
      title="确认学期数据并锁定"
      ok-text="确认锁定"
      cancel-text="取消"
      :confirm-loading="confirming"
      @ok="confirmSemester"
    >
      <Alert
        class="audit__warn"
        type="warning"
        show-icon
        message="确认锁定后学生、班主任、学院均无法再变更申报数据。"
      />
      <p class="audit__hint">
        本院已通过的
        <strong>{{ currentStats.passed }}</strong>
        条申报将固化并推送学生处终审；已驳回的
        <strong>{{ currentStats.rejected }}</strong>
        条不会被推送。
      </p>
      <p class="audit__hint">
        锁定是<strong>学期级</strong>的：同学期其他学院尚未审完的记录会一并被冻结，需由学生处重新开启该学期才能继续处理。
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
        <Space v-if="detail.application.state === 'COLLEGE_PENDING'">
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
  background: linear-gradient(120deg, #10239e 0%, #2f54eb 55%, #597ef7 100%);
  box-shadow: 0 6px 18px rgb(16 35 158 / 22%);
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

.stats__icon--blue {
  color: #1677ff;
  background: #e6f4ff;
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

.progress-card {
  margin-bottom: 16px;
  border-radius: 10px;
  box-shadow: 0 1px 4px rgb(0 0 0 / 6%);
}

.progress-card__hint {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.progress-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}

.progress-item {
  display: block;
  width: 100%;
  padding: 12px 14px;
  text-align: left;
  cursor: pointer;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  transition:
    border-color 0.2s,
    background 0.2s;
}

.progress-item:hover {
  background: #f0f5ff;
  border-color: #adc6ff;
}

.progress-item.is-active {
  background: #e6f4ff;
  border-color: #1677ff;
}

.progress-item__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.progress-item__name {
  font-size: 13px;
  font-weight: 500;
  color: rgb(0 0 0 / 88%);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.progress-item__grade {
  flex: 0 0 auto;
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.progress-item__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.progress-item__pending {
  color: #d46b08;
}

.progress-item__passed {
  color: #389e0d;
}

.progress-item__rejected {
  color: #cf1322;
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

.toolbar__select--sm {
  width: 120px;
}

.table-card__notice {
  margin-bottom: 12px;
  border-radius: 8px;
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

  .progress-list {
    grid-template-columns: minmax(0, 1fr);
  }

  .toolbar__search,
  .toolbar__select,
  .toolbar__select--sm {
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
