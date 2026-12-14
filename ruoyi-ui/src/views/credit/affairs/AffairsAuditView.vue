<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  ArrowDown,
  Check,
  Checked,
  Clock,
  Close,
  Download,
  Search,
  Select as SelectIcon,
  View,
  Warning,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as auditApi from '@/api/credit/audit'
import * as baseData from '@/api/credit/baseData'
import * as catalog from '@/api/credit/catalog'
import { exportAffairs, exportAffairsAcademicSummary, exportAffairsSummary } from '@/api/credit/export'
import { ApiError } from '@/api/credit/http'
import AiReasonList from '@/components/credit/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/credit/ApplicationDetailDrawer.vue'
import { aiTagType, formatCredit, formatDateTime, stateTagType } from '@/utils/credit/application'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref([])
const colleges = ref([])
const competitionTypes = ref([])
const stats = ref(null)

const filters = reactive({
  semesterId: undefined,
  state: 'STUDENT_AFFAIRS_PENDING',
  aiOverall: '',
  keyword: '',
  collegeId: undefined,
  competitionType: undefined,
})

const tableRef = ref(null)
const selected = ref([])

const auditOpen = ref(false)
const auditAction = ref('PASS')
const auditIds = ref([])
const auditRemark = ref('')
const auditing = ref(false)
const exporting = ref(false)

const drawerOpen = ref(false)
const detailId = ref(null)
const drawerRef = ref(null)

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

const collegeOptions = computed(() => colleges.value.map((c) => ({ value: c.id, label: c.name })))
const auditTargets = computed(() => rows.value.filter((row) => auditIds.value.includes(row.id)))
const auditTitle = computed(() => {
  const verb = auditAction.value === 'PASS' ? '认定' : '驳回'
  return auditIds.value.length > 1 ? `批量${verb} ${auditIds.value.length} 条申报` : `确认${verb}该申报`
})
const currentStats = computed(() => stats.value ?? { total: 0, aiAnomaly: 0, pending: 0, reviewed: 0, passed: 0, rejected: 0 })
const approvedRate = computed(() => {
  const { total: t, passed } = currentStats.value
  return t > 0 ? Math.round((passed / t) * 1000) / 10 : 0
})
const publicView = computed(() => filters.state === 'FINAL_APPROVED')

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

function isSelectable(row) {
  return row.state === 'STUDENT_AFFAIRS_PENDING'
}

function onSelectionChange(list) {
  selected.value = list.map((item) => item.id)
}

function clearSelection() {
  selected.value = []
  tableRef.value?.clearSelection()
}

async function onExportCommand(cmd) {
  const map = {
    'academic-summary': exportAffairsAcademicSummary,
    detail: exportAffairs,
    summary: exportAffairsSummary,
  }
  const run = map[cmd]
  if (!run) return
  exporting.value = true
  try {
    await run(filters.semesterId)
    ElMessage.success('导出已开始，请留意浏览器下载')
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    exporting.value = false
  }
}

function baseParams() {
  return {
    state: filters.state,
    aiOverall: filters.aiOverall,
    semesterId: filters.semesterId,
    keyword: filters.keyword.trim() || undefined,
    collegeId: filters.collegeId,
    competitionType: filters.competitionType,
  }
}

async function load() {
  loading.value = true
  try {
    const result = await auditApi.affairsQueue({ ...baseParams(), page: page.value, size: size.value })
    rows.value = result.list
    total.value = result.total
    selected.value = []
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function loadOverview() {
  try {
    stats.value = await auditApi.affairsStats(filters.semesterId)
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

async function refresh() {
  await Promise.all([load(), loadOverview()])
}

function search() {
  page.value = 1
  void load()
}

function searchAll() {
  page.value = 1
  void refresh()
}

function resetFilters() {
  filters.state = 'STUDENT_AFFAIRS_PENDING'
  filters.aiOverall = ''
  filters.keyword = ''
  filters.collegeId = undefined
  filters.competitionType = undefined
  searchAll()
}

function showPublicList() {
  filters.state = 'FINAL_APPROVED'
  filters.aiOverall = ''
  page.value = 1
  void load()
}

async function loadSemesters() {
  try {
    semesters.value = await catalog.listSemesterOptions()
    const target = semesters.value.find((s) => s.current) ?? semesters.value[0]
    if (target) filters.semesterId = target.id
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

async function loadOptions() {
  try {
    const [c, t] = await Promise.all([baseData.listColleges(), catalog.listProjectTypeOptions(true)])
    colleges.value = c
    competitionTypes.value = t
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

function onPageChange(next) {
  page.value = next
  void load()
}

function onSizeChange(next) {
  size.value = next
  page.value = 1
  void load()
}

function openDetail(id) {
  detailId.value = id
  drawerOpen.value = true
}

function askAudit(action, ids) {
  if (ids.length === 0) return
  auditAction.value = action
  auditIds.value = ids
  auditRemark.value = ''
  auditOpen.value = true
}

async function confirmAudit() {
  auditing.value = true
  try {
    const result = await auditApi.affairsBatch({
      action: auditAction.value,
      ids: auditIds.value,
      remark: auditRemark.value.trim() || undefined,
    })
    const verb = auditAction.value === 'PASS' ? '认定' : '驳回'
    if (result.failed.length === 0) {
      ElMessage.success(`已${verb} ${result.succeeded} 条申报`)
    } else if (result.succeeded === 0) {
      ElMessage.error(`${verb}失败：${result.failed[0].message}`)
    } else {
      ElMessage.warning(`已${verb} ${result.succeeded} 条，${result.failed.length} 条未处理（${result.failed[0].message}）`)
    }
    auditOpen.value = false
    clearSelection()
    await refresh()
    await drawerRef.value?.reload()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    auditing.value = false
  }
}

function rowClassName({ row }) {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await Promise.all([loadSemesters(), loadOptions()])
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">学生处 · 最终认定</div>
        <h2 class="hero__title">全校学分认定终审</h2>
        <div class="hero__meta">
          <span>各学院锁定推送的申报在此完成终审</span>
          <el-tag v-if="semesters.length" effect="light" size="small" class="hero__tag">
            {{ semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期' }}
          </el-tag>
        </div>
      </div>

      <div class="hero__action">
        <el-button size="large" :icon="View" :disabled="publicView" @click="showPublicList">
          {{ publicView ? '认定清单公示中' : '查看认定清单' }}
        </el-button>
        <el-dropdown trigger="click" placement="bottom-end" @command="onExportCommand">
          <el-button size="large" :icon="Download" :loading="exporting">
            导出
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="academic-summary">学年学分认定信息汇总表（Excel）</el-dropdown-item>
              <el-dropdown-item command="detail">全校明细（含学院）</el-dropdown-item>
              <el-dropdown-item command="summary">学院汇总（学生数 / 记录数 / 总学分）</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </section>

    <el-alert
      v-if="publicView"
      class="notice"
      type="success"
      show-icon
      :closable="false"
      :title="`认定清单公示视图：共 ${total} 条已认定申报，可按学院或学期（批次）核对。`"
    />
    <el-alert
      v-else-if="currentStats.pending > 0"
      class="notice"
      type="info"
      show-icon
      :closable="false"
      :title="`全校还有 ${currentStats.pending} 条申报待终审。`"
    />

    <section class="stats">
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--purple"><el-icon><Checked /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.total }}</div><div class="stats__label">全校申报总数</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--orange"><el-icon><Clock /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.pending }}</div><div class="stats__label">待终审</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--red"><el-icon><Warning /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.aiAnomaly }}</div><div class="stats__label">AI 异常</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--green"><el-icon><Check /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.passed }}</div><div class="stats__label">认定通过</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--grey"><el-icon><Close /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.rejected }}</div><div class="stats__label">最终不通过</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--cyan"><el-icon><SelectIcon /></el-icon></div>
          <div>
            <div class="stats__value">{{ approvedRate }}%</div>
            <div class="stats__label">认定率（{{ currentStats.passed }}/{{ currentStats.total }}）</div>
          </div>
        </div>
      </el-card>
    </section>

    <el-card class="toolbar" shadow="never">
      <div class="toolbar__inner">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索竞赛名称 / 学生姓名 / 学号"
          clearable
          class="toolbar__search"
          @keyup.enter="search"
          @clear="search"
        >
          <template #append><el-button :icon="Search" @click="search" /></template>
        </el-input>
        <el-select v-model="filters.state" class="toolbar__select" @change="search">
          <el-option v-for="o in STATE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.collegeId" placeholder="学院" clearable filterable class="toolbar__select" @change="search">
          <el-option v-for="o in collegeOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.aiOverall" class="toolbar__select" @change="search">
          <el-option v-for="o in AI_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.competitionType" placeholder="项目类型" clearable class="toolbar__select" @change="search">
          <el-option v-for="o in competitionTypes" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-if="semesters.length > 1" v-model="filters.semesterId" placeholder="学期 / 批次" clearable class="toolbar__select" @change="searchAll">
          <el-option v-for="s in semesters" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="rows"
        row-key="id"
        :row-class-name="rowClassName"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="48" :selectable="isSelectable" />
        <el-table-column label="申报人" width="160" fixed="left">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.studentName ?? '—' }}</div>
            <div class="cell__sub">{{ row.studentNo }}</div>
          </template>
        </el-table-column>
        <el-table-column label="学院 / 班级" width="210">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.collegeName ?? '—' }}</div>
            <div class="cell__sub">{{ row.className ?? '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申报项目" min-width="240">
          <template #default="{ row }">
            <div class="cell__primary cell__primary--wrap">{{ row.competitionName }}</div>
            <div class="cell__sub">{{ row.competitionType }}</div>
          </template>
        </el-table-column>
        <el-table-column label="级别 / 获奖" width="160">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.awardLevel }}</div>
            <div class="cell__sub">{{ row.competitionLevel }} · {{ row.position }}</div>
          </template>
        </el-table-column>
        <el-table-column label="认定学分" width="110">
          <template #default="{ row }">
            <span v-if="row.state === 'FINAL_APPROVED' && row.finalCredit != null" class="cell__credit">
              {{ formatCredit(row.finalCredit) }}
            </span>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="AI 审核" width="110">
          <template #default="{ row }">
            <el-tooltip v-if="row.aiReasons" placement="top">
              <template #content><AiReasonList :reasons="row.aiReasons" /></template>
              <el-tag :type="aiTagType(row.aiOverall)" size="small">{{ row.aiOverallText ?? '待审核' }}</el-tag>
            </el-tooltip>
            <el-tag v-else :type="aiTagType(row.aiOverall)" size="small">待审核</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }"><span class="cell__sub">{{ formatDateTime(row.submittedAt) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="stateTagType(row.state)" size="small">{{ row.stateText ?? row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row.id)">详情</el-button>
            <template v-if="row.state === 'STUDENT_AFFAIRS_PENDING'">
              <el-button link type="success" size="small" @click="askAudit('PASS', [row.id])">认定</el-button>
              <el-button link type="danger" size="small" @click="askAudit('REJECT', [row.id])">驳回</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-pagination">
        <el-pagination
          :current-page="page"
          :page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>
    </el-card>

    <transition name="slide-up">
      <div v-if="selected.length" class="batch-bar">
        <span class="batch-bar__text">已选 <strong>{{ selected.length }}</strong> 条</span>
        <div class="toolbar-group">
          <el-button type="primary" :icon="Check" @click="askAudit('PASS', selected)">批量认定</el-button>
          <el-button type="danger" plain :icon="Close" @click="askAudit('REJECT', selected)">批量驳回</el-button>
          <el-button text @click="clearSelection">取消选择</el-button>
        </div>
      </div>
    </transition>

    <el-dialog v-model="auditOpen" :title="auditTitle" width="480px">
      <p v-if="auditAction === 'PASS'" class="audit__hint">
        确认后，系统按同一赛事同一赛季的最高获奖级别和成员次数限制核算学分。审核结论提交后不可改判。
      </p>
      <p v-else class="audit__hint">
        驳回后该申报为最终不通过并进入终态，学生不可重提，学院也无法再改判。
      </p>
      <el-alert
        v-if="auditAction === 'REJECT'"
        class="audit__warn"
        type="warning"
        show-icon
        :closable="false"
        title="学生处驳回会覆盖学院的通过结论，审核链会记录本次推翻关系。"
      />
      <ul class="audit__list">
        <li v-for="row in auditTargets.slice(0, 5)" :key="row.id">
          <span class="audit__list-name">{{ row.studentName }}</span>
          <span class="audit__list-comp">{{ row.competitionName }}</span>
        </li>
        <li v-if="auditIds.length > 5" class="audit__list-more">等共 {{ auditIds.length }} 条</li>
      </ul>
      <el-input
        v-if="auditAction === 'REJECT'"
        v-model="auditRemark"
        type="textarea"
        :rows="3"
        :maxlength="500"
        show-word-limit
        placeholder="驳回原因（选填，但建议填写便于学生理解）"
        class="audit__remark"
      />
      <template #footer>
        <el-button @click="auditOpen = false">再想想</el-button>
        <el-button :type="auditAction === 'PASS' ? 'primary' : 'danger'" :loading="auditing" @click="confirmAudit">
          {{ auditAction === 'PASS' ? '确认认定' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>

    <ApplicationDetailDrawer ref="drawerRef" v-model:open="drawerOpen" :application-id="detailId" show-applicant>
      <template #actions="{ detail }">
        <div v-if="detail.application.state === 'STUDENT_AFFAIRS_PENDING'" class="toolbar-group">
          <el-button type="danger" plain :icon="Close" @click="askAudit('REJECT', [detail.application.id])">驳回</el-button>
          <el-button type="primary" :icon="Check" @click="askAudit('PASS', [detail.application.id])">认定</el-button>
        </div>
        <span v-else class="audit__done">该申报已{{ detail.application.stateText }}，无需再次审核</span>
      </template>
    </ApplicationDetailDrawer>
  </div>
</template>

<style scoped>
.hero {
  display: flex; align-items: center; gap: 24px; padding: 24px; border-radius: 12px; color: #fff;
  background: linear-gradient(120deg, #22075e 0%, #531dab 55%, #722ed1 100%);
  box-shadow: 0 6px 18px rgb(34 7 94 / 24%);
}
.hero__main { flex: 1; min-width: 0; }
.hero__action { display: flex; flex-shrink: 0; align-items: center; gap: 12px; }
.hero__label { font-size: 12px; letter-spacing: 1px; opacity: 0.85; }
.hero__title { margin: 4px 0 8px; font-size: 22px; font-weight: 600; color: #fff; }
.hero__meta { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; font-size: 13px; opacity: 0.95; }
.hero__tag { margin: 0; }
.notice { margin-top: 16px; border-radius: 10px; }
.stats { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 16px; margin: 16px 0; }
.stats__card { border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.stats__body { display: flex; align-items: center; gap: 12px; }
.stats__icon { display: flex; align-items: center; justify-content: center; flex: 0 0 auto; width: 40px; height: 40px; border-radius: 10px; font-size: 18px; }
.stats__icon--purple { color: #531dab; background: #f9f0ff; }
.stats__icon--orange { color: #d46b08; background: #fff7e6; }
.stats__icon--red { color: #cf1322; background: #fff1f0; }
.stats__icon--green { color: #389e0d; background: #f6ffed; }
.stats__icon--grey { color: rgb(0 0 0 / 55%); background: #fafafa; }
.stats__icon--cyan { color: #08979c; background: #e6fffb; }
.stats__value { font-size: 20px; font-weight: 600; line-height: 1.2; }
.stats__label { font-size: 12px; color: rgb(0 0 0 / 45%); }
.toolbar, .table-card { border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.toolbar { margin-bottom: 16px; }
.toolbar__inner { display: flex; flex-wrap: wrap; gap: 12px; }
.toolbar__search { flex: 1 1 240px; max-width: 340px; }
.toolbar__select { width: 150px; }
.cell__primary { font-weight: 500; color: rgb(0 0 0 / 88%); }
.cell__primary--wrap { white-space: normal; }
.cell__sub { font-size: 12px; color: rgb(0 0 0 / 45%); }
.cell__credit { font-weight: 600; color: #531dab; }
.batch-bar {
  position: sticky; bottom: 0; z-index: 10; display: flex; align-items: center; justify-content: space-between;
  flex-wrap: wrap; gap: 12px; margin-top: 16px; padding: 12px 20px; background: #fff;
  border: 1px solid #efdbff; border-radius: 10px; box-shadow: 0 -4px 16px rgb(0 0 0 / 8%);
}
.batch-bar__text { font-size: 14px; color: rgb(0 0 0 / 65%); }
.batch-bar__text strong { font-size: 18px; color: #531dab; }
.audit__hint { font-size: 13px; color: rgb(0 0 0 / 65%); }
.audit__warn { margin-bottom: 12px; }
.audit__list { margin: 12px 0 0; padding: 10px 12px; list-style: none; background: #fafafa; border-radius: 8px; max-height: 180px; overflow: auto; }
.audit__list li { display: flex; justify-content: space-between; gap: 12px; font-size: 12px; line-height: 1.9; }
.audit__list-name { color: rgb(0 0 0 / 65%); flex: 0 0 auto; }
.audit__list-comp { color: rgb(0 0 0 / 88%); text-align: right; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.audit__list-more { color: rgb(0 0 0 / 45%); justify-content: flex-end; }
.audit__remark { margin-top: 12px; }
.audit__done { font-size: 13px; color: rgb(0 0 0 / 45%); }
:deep(.row-anomaly td:first-child) { box-shadow: inset 3px 0 0 #ff4d4f; }
@media (max-width: 1200px) { .stats { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
@media (max-width: 768px) {
  .hero { flex-direction: column; align-items: flex-start; gap: 16px; }
  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
