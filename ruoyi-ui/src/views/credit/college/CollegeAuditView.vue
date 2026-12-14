<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Check,
  Clock,
  Close,
  Download,
  Lock,
  OfficeBuilding,
  Refresh,
  Search,
  Select as SelectIcon,
  Warning,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as auditApi from '@/api/credit/audit'
import * as catalog from '@/api/credit/catalog'
import { exportCollege } from '@/api/credit/export'
import { ApiError } from '@/api/credit/http'
import AiReasonList from '@/components/credit/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/credit/ApplicationDetailDrawer.vue'
import { aiTagType, formatDateTime, stateTagType } from '@/utils/credit/application'

const props = defineProps({
  abnormalOnly: { type: Boolean, default: false },
})

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref([])
const progress = ref([])
const stats = ref(null)
const competitionTypes = ref([])

const filters = reactive({
  semesterId: undefined,
  state: props.abnormalOnly ? 'ALL' : 'COLLEGE_PENDING',
  aiOverall: '',
  keyword: '',
  classId: undefined,
  grade: undefined,
  competitionType: undefined,
})

const gradeOptions = computed(() =>
  [...new Set(progress.value.map((p) => p.grade))].sort().map((g) => ({ value: g, label: `${g} 级` })),
)

const classOptions = computed(() => {
  const seen = new Map()
  for (const item of progress.value) {
    if (!seen.has(item.classId)) seen.set(item.classId, item.className)
  }
  return [...seen].map(([value, label]) => ({ value, label }))
})

const tableRef = ref(null)
const selected = ref([])

const auditOpen = ref(false)
const auditAction = ref('PASS')
const auditIds = ref([])
const auditRemark = ref('')
const auditing = ref(false)

const confirmOpen = ref(false)
const confirming = ref(false)
const exporting = ref(false)

const drawerOpen = ref(false)
const detailId = ref(null)
const drawerRef = ref(null)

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

const auditTargets = computed(() => rows.value.filter((row) => auditIds.value.includes(row.id)))
const auditTitle = computed(() => {
  const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
  return auditIds.value.length > 1 ? `批量${verb} ${auditIds.value.length} 条申报` : `确认${verb}该申报`
})
const currentStats = computed(() => stats.value ?? { total: 0, aiAnomaly: 0, pending: 0, reviewed: 0, passed: 0, rejected: 0 })
const completionRate = computed(() => {
  const { total: t, reviewed } = currentStats.value
  return t > 0 ? Math.round((reviewed / t) * 1000) / 10 : 0
})
const currentSemester = computed(() => semesters.value.find((s) => s.id === filters.semesterId))
const semesterLocked = computed(() => {
  const status = currentSemester.value?.status
  return status !== undefined && status !== 'ACTIVE'
})
const confirmBlocked = computed(() => currentStats.value.pending > 0 || semesterLocked.value)
const confirmHint = computed(() => {
  if (currentSemester.value && semesterLocked.value) {
    return `学期「${currentSemester.value.name}」已${currentSemester.value.status === 'LOCKED' ? '锁定' : '归档'}，无需再次确认`
  }
  return confirmBlocked.value ? '本院仍有未审核记录，需全部处理完毕才能确认锁定' : ''
})

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

function isSelectable(row) {
  return row.state === 'COLLEGE_PENDING'
}

function onSelectionChange(list) {
  selected.value = list.map((item) => item.id)
}

function clearSelection() {
  selected.value = []
  tableRef.value?.clearSelection()
}

async function onExport() {
  exporting.value = true
  try {
    await exportCollege(filters.semesterId)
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
    classId: filters.classId,
    grade: filters.grade,
    competitionType: filters.competitionType,
  }
}

async function load() {
  loading.value = true
  try {
    const params = { ...baseParams(), page: page.value, size: size.value }
    const result = props.abnormalOnly ? await auditApi.collegeAnomalies(params) : await auditApi.collegeQueue(params)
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
    const [s, p] = await Promise.all([
      auditApi.collegeStats(filters.semesterId),
      auditApi.collegeProgress(filters.semesterId),
    ])
    stats.value = s
    progress.value = p
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

async function refresh() {
  await Promise.all([load(), loadOverview()])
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

async function loadCompetitionTypes() {
  try {
    competitionTypes.value = await catalog.listProjectTypeOptions(true)
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

function search() {
  page.value = 1
  void refresh()
}

function searchList() {
  page.value = 1
  void load()
}

function resetFilters() {
  filters.state = props.abnormalOnly ? 'ALL' : 'COLLEGE_PENDING'
  filters.aiOverall = ''
  filters.keyword = ''
  filters.classId = undefined
  filters.grade = undefined
  filters.competitionType = undefined
  search()
}

function filterByClass(item) {
  filters.classId = filters.classId === item.classId ? undefined : item.classId
  filters.state = 'ALL'
  search()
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
    const result = await auditApi.collegeBatch({
      action: auditAction.value,
      ids: auditIds.value,
      remark: auditRemark.value.trim() || undefined,
    })
    const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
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

async function confirmSemester() {
  confirming.value = true
  try {
    const count = await auditApi.collegeConfirmSemester(filters.semesterId)
    ElMessage.success(`学期数据已确认锁定，推送学生处 ${count} 条申报`)
    confirmOpen.value = false
    await refresh()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    confirming.value = false
  }
}

function rowClassName({ row }) {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await Promise.all([loadSemesters(), loadCompetitionTypes()])
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">{{ abnormalOnly ? '异常 / 不通过专项' : '学院审核' }}</div>
        <h2 class="hero__title">{{ abnormalOnly ? '本院问题数据' : '本院申报审核' }}</h2>
        <div class="hero__meta">
          <span>
            {{
              abnormalOnly
                ? '汇总 AI 异常、系统异常与已驳回记录，便于集中复核'
                : '仅显示您所属学院的申报数据'
            }}
          </span>
          <el-tag v-if="semesters.length" type="primary" size="small" class="hero__tag">
            {{ semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期' }}
          </el-tag>
        </div>
      </div>

      <div v-if="!abnormalOnly" class="hero__action">
        <el-button size="large" :icon="Download" :loading="exporting" @click="onExport">导出本院明细</el-button>
        <el-tooltip :disabled="!confirmHint" :content="confirmHint">
          <span>
            <el-button type="primary" size="large" :icon="Lock" :disabled="confirmBlocked" @click="confirmOpen = true">
              {{ semesterLocked ? '学期已锁定' : '学期数据确认' }}
            </el-button>
          </span>
        </el-tooltip>
      </div>
    </section>

    <el-alert
      v-if="!abnormalOnly && semesterLocked"
      class="notice"
      type="success"
      show-icon
      :closable="false"
      :title="`学期「${currentSemester?.name}」数据已确认锁定，本院申报已推送学生处终审，此处仅供回看。`"
    />
    <el-alert
      v-else-if="!abnormalOnly && confirmBlocked"
      class="notice"
      type="info"
      show-icon
      :closable="false"
      :title="`本院还有 ${currentStats.pending} 条申报待学院审核，全部处理完毕后方可执行学期数据确认。`"
    />

    <section class="stats">
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--blue"><el-icon><OfficeBuilding /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.total }}</div><div class="stats__label">本院申报总数</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--orange"><el-icon><Clock /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.pending }}</div><div class="stats__label">待学院审核</div></div>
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
          <div><div class="stats__value">{{ currentStats.passed }}</div><div class="stats__label">学院通过</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--grey"><el-icon><Close /></el-icon></div>
          <div><div class="stats__value">{{ currentStats.rejected }}</div><div class="stats__label">学院不通过</div></div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--cyan"><el-icon><SelectIcon /></el-icon></div>
          <div>
            <div class="stats__value">{{ completionRate }}%</div>
            <div class="stats__label">审核完成率（{{ currentStats.reviewed }}/{{ currentStats.total }}）</div>
          </div>
        </div>
      </el-card>
    </section>

    <el-card class="progress-card" shadow="never">
      <template #header>
        <div class="progress-card__head">
          <span>各班级审核完成进度</span>
          <span class="progress-card__hint">点击班级可直接筛选明细</span>
        </div>
      </template>
      <el-empty v-if="progress.length === 0" :image-size="60" description="本院当期还没有申报数据" />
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
          <el-progress
            :percentage="Number(item.percent)"
            :color="item.pending > 0 ? '#1677ff' : '#52c41a'"
            :stroke-width="6"
          />
          <div class="progress-item__meta">
            <span>共 {{ item.total }} 条</span>
            <span v-if="item.pending" class="progress-item__pending">待审 {{ item.pending }}</span>
            <span class="progress-item__passed">通过 {{ item.passed }}</span>
            <span v-if="item.rejected" class="progress-item__rejected">不通过 {{ item.rejected }}</span>
          </div>
        </button>
      </div>
    </el-card>

    <el-card class="toolbar" shadow="never">
      <div class="toolbar__inner">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索竞赛名称 / 学生姓名 / 学号"
          clearable
          class="toolbar__search"
          @keyup.enter="searchList"
          @clear="searchList"
        >
          <template #append><el-button :icon="Search" @click="searchList" /></template>
        </el-input>
        <el-select v-model="filters.state" class="toolbar__select" @change="searchList">
          <el-option v-for="o in STATE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.aiOverall" class="toolbar__select" @change="searchList">
          <el-option v-for="o in AI_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.classId" placeholder="班级" clearable class="toolbar__select" @change="searchList">
          <el-option v-for="o in classOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.grade" placeholder="年级" clearable class="toolbar__select toolbar__select--sm" @change="searchList">
          <el-option v-for="o in gradeOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-model="filters.competitionType" placeholder="项目类型" clearable class="toolbar__select" @change="searchList">
          <el-option v-for="o in competitionTypes" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select v-if="semesters.length > 1" v-model="filters.semesterId" placeholder="学期" clearable class="toolbar__select" @change="search">
          <el-option v-for="s in semesters" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <el-alert
        v-if="abnormalOnly"
        class="table-card__notice"
        type="warning"
        show-icon
        :closable="false"
        :title="`共 ${total} 条问题数据（AI 异常、系统异常或已驳回）`"
      />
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
        <el-table-column label="班级 / 年级" width="190">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.className ?? '—' }}</div>
            <div class="cell__sub">{{ row.collegeName ?? '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申报项目" min-width="240">
          <template #default="{ row }">
            <div class="cell__primary cell__primary--wrap">{{ row.competitionName }}</div>
            <div class="cell__sub">{{ row.competitionType }}</div>
          </template>
        </el-table-column>
        <el-table-column label="级别 / 获奖" width="170">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.awardLevel }}</div>
            <div class="cell__sub">{{ row.competitionLevel }} · {{ row.position }}</div>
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
        <el-table-column label="材料" width="80">
          <template #default="{ row }"><span class="cell__sub">{{ row.attachmentCount }} 份</span></template>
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
            <template v-if="row.state === 'COLLEGE_PENDING'">
              <el-button link type="success" size="small" @click="askAudit('PASS', [row.id])">通过</el-button>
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
          <el-button type="primary" :icon="Check" @click="askAudit('PASS', selected)">批量通过</el-button>
          <el-button type="danger" plain :icon="Close" @click="askAudit('REJECT', selected)">批量驳回</el-button>
          <el-button text @click="clearSelection">取消选择</el-button>
        </div>
      </div>
    </transition>

    <el-dialog v-model="auditOpen" :title="auditTitle" width="480px">
      <p class="audit__hint">
        {{
          auditAction === 'PASS'
            ? '通过后该记录将进入学期数据确认环节，确认锁定后推送学生处终审。'
            : '驳回后学生可修改材料重新提交，本次审核意见将展示给学生，并留痕为推翻班主任结果。'
        }}
      </p>
      <el-alert
        v-if="auditAction === 'REJECT'"
        class="audit__warn"
        type="warning"
        show-icon
        :closable="false"
        title="学院驳回会覆盖班主任的通过结论，审核链会记录本次推翻关系。"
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
          {{ auditAction === 'PASS' ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="confirmOpen" title="确认学期数据并锁定" width="480px">
      <el-alert
        class="audit__warn"
        type="warning"
        show-icon
        :closable="false"
        title="确认锁定后学生、班主任、学院均无法再变更申报数据。"
      />
      <p class="audit__hint">
        本院已通过的 <strong>{{ currentStats.passed }}</strong> 条申报将固化并推送学生处终审；已驳回的
        <strong>{{ currentStats.rejected }}</strong> 条不会被推送。
      </p>
      <p class="audit__hint">
        锁定是<strong>学期级</strong>的：同学期其他学院尚未审完的记录会一并被冻结，需由学生处重新开启该学期才能继续处理。
      </p>
      <template #footer>
        <el-button @click="confirmOpen = false">取消</el-button>
        <el-button type="primary" :loading="confirming" @click="confirmSemester">确认锁定</el-button>
      </template>
    </el-dialog>

    <ApplicationDetailDrawer ref="drawerRef" v-model:open="drawerOpen" :application-id="detailId" show-applicant>
      <template #actions="{ detail }">
        <div v-if="detail.application.state === 'COLLEGE_PENDING'" class="toolbar-group">
          <el-button type="danger" plain :icon="Close" @click="askAudit('REJECT', [detail.application.id])">驳回</el-button>
          <el-button type="primary" :icon="Check" @click="askAudit('PASS', [detail.application.id])">通过</el-button>
        </div>
        <span v-else class="audit__done">该申报已{{ detail.application.stateText }}，无需再次审核</span>
      </template>
    </ApplicationDetailDrawer>
  </div>
</template>

<style scoped>
.hero {
  display: flex; align-items: center; gap: 24px; padding: 24px; border-radius: 12px; color: #fff;
  background: linear-gradient(120deg, #10239e 0%, #2f54eb 55%, #597ef7 100%);
  box-shadow: 0 6px 18px rgb(16 35 158 / 22%);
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
.stats__icon--blue { color: #1677ff; background: #e6f4ff; }
.stats__icon--orange { color: #d46b08; background: #fff7e6; }
.stats__icon--red { color: #cf1322; background: #fff1f0; }
.stats__icon--green { color: #389e0d; background: #f6ffed; }
.stats__icon--grey { color: rgb(0 0 0 / 55%); background: #fafafa; }
.stats__icon--cyan { color: #08979c; background: #e6fffb; }
.stats__value { font-size: 20px; font-weight: 600; line-height: 1.2; }
.stats__label { font-size: 12px; color: rgb(0 0 0 / 45%); }
.progress-card { margin-bottom: 16px; border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.progress-card__head { display: flex; align-items: center; justify-content: space-between; }
.progress-card__hint { font-size: 12px; font-weight: 400; color: rgb(0 0 0 / 45%); }
.progress-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; }
.progress-item {
  text-align: left; padding: 12px; background: #fafafa; border: 1px solid #f0f0f0; border-radius: 8px; cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;
}
.progress-item:hover { border-color: #91caff; }
.progress-item.is-active { background: #e6f4ff; border-color: #1677ff; }
.progress-item__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.progress-item__name { font-size: 13px; font-weight: 600; color: rgb(0 0 0 / 88%); }
.progress-item__grade { font-size: 12px; color: rgb(0 0 0 / 45%); }
.progress-item__meta { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 6px; font-size: 12px; color: rgb(0 0 0 / 45%); }
.progress-item__pending { color: #d46b08; }
.progress-item__passed { color: #389e0d; }
.progress-item__rejected { color: #cf1322; }
.toolbar, .table-card { border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.toolbar { margin-bottom: 16px; }
.toolbar__inner { display: flex; flex-wrap: wrap; gap: 12px; }
.toolbar__search { flex: 1 1 240px; max-width: 340px; }
.toolbar__select { width: 150px; }
.toolbar__select--sm { width: 110px; }
.table-card__notice { margin-bottom: 12px; }
.cell__primary { font-weight: 500; color: rgb(0 0 0 / 88%); }
.cell__primary--wrap { white-space: normal; }
.cell__sub { font-size: 12px; color: rgb(0 0 0 / 45%); }
.batch-bar {
  position: sticky; bottom: 0; z-index: 10; display: flex; align-items: center; justify-content: space-between;
  flex-wrap: wrap; gap: 12px; margin-top: 16px; padding: 12px 20px; background: #fff;
  border: 1px solid #e6f4ff; border-radius: 10px; box-shadow: 0 -4px 16px rgb(0 0 0 / 8%);
}
.batch-bar__text { font-size: 14px; color: rgb(0 0 0 / 65%); }
.batch-bar__text strong { font-size: 18px; color: #1677ff; }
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
