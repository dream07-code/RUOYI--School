<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Check, Clock, Close, Refresh, Search, Upload, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as auditApi from '@/api/credit/audit'
import * as catalog from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import AiReasonList from '@/components/credit/AiReasonList.vue'
import ApplicationDetailDrawer from '@/components/credit/ApplicationDetailDrawer.vue'
import { aiTagType, formatDateTime, stateTagType } from '@/utils/credit/application'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const semesters = ref([])
const filters = reactive({
  semesterId: undefined,
  state: 'TEACHER_PENDING',
  aiOverall: '',
  keyword: '',
})

const pendingCount = ref(0)
const anomalyCount = ref(0)
const passedCount = ref(0)

const tableRef = ref(null)
const selected = ref([])

const auditOpen = ref(false)
const auditAction = ref('PASS')
const auditIds = ref([])
const auditRemark = ref('')
const auditing = ref(false)

const submitOpen = ref(false)
const submitting = ref(false)

const drawerOpen = ref(false)
const detailId = ref(null)
const drawerRef = ref(null)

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

const auditTargets = computed(() => rows.value.filter((row) => auditIds.value.includes(row.id)))
const auditTitle = computed(() => {
  const verb = auditAction.value === 'PASS' ? '通过' : '驳回'
  return auditIds.value.length > 1 ? `批量${verb} ${auditIds.value.length} 条申报` : `确认${verb}该申报`
})
const submitBlocked = computed(() => pendingCount.value > 0)

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

function isSelectable(row) {
  return row.state === 'TEACHER_PENDING'
}

function onSelectionChange(list) {
  selected.value = list.map((item) => item.id)
}

function clearSelection() {
  selected.value = []
  tableRef.value?.clearSelection()
}

async function load() {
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
    selected.value = []
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function loadStats() {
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
    ElMessage.error(errText(e))
  }
}

async function refresh() {
  await Promise.all([load(), loadStats()])
}

async function loadSemesters() {
  try {
    semesters.value = await catalog.listSemesterOptions()
    const current = semesters.value.find((s) => s.current)
    if (current) {
      filters.semesterId = current.id
    }
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

function search() {
  page.value = 1
  void refresh()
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
    const result = await auditApi.teacherBatch({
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

async function confirmSubmit() {
  submitting.value = true
  try {
    const count = await auditApi.teacherSubmit(filters.semesterId)
    ElMessage.success(`已提交至学院，共推送 ${count} 条申报`)
    submitOpen.value = false
    await refresh()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    submitting.value = false
  }
}

function rowClassName({ row }) {
  return row.aiOverall === 'ANOMALY' ? 'row-anomaly' : ''
}

onMounted(async () => {
  await loadSemesters()
  await refresh()
})
</script>

<template>
  <div class="page-container">
    <section class="hero">
      <div class="hero__main">
        <div class="hero__label">班主任审核</div>
        <h2 class="hero__title">本班申报审核</h2>
        <div class="hero__meta">
          <span>仅显示您所带班级的申报数据</span>
          <el-tag v-if="semesters.length" type="primary" size="small" class="hero__tag">
            {{ semesters.find((s) => s.id === filters.semesterId)?.name ?? '全部学期' }}
          </el-tag>
        </div>
      </div>

      <div class="hero__action">
        <el-tooltip :disabled="!submitBlocked" content="本班仍有未审核记录，需全部处理完毕才能提交">
          <span>
            <el-button type="primary" size="large" :icon="Upload" :disabled="submitBlocked" @click="submitOpen = true">
              提交至学院
            </el-button>
          </span>
        </el-tooltip>
      </div>
    </section>

    <el-alert
      v-if="submitBlocked"
      class="notice"
      type="info"
      show-icon
      :closable="false"
      :title="`本班还有 ${pendingCount} 条申报待审核，全部处理完毕后方可提交至学院。`"
    />

    <section class="stats">
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--blue"><el-icon><Clock /></el-icon></div>
          <div>
            <div class="stats__value">{{ pendingCount }}</div>
            <div class="stats__label">待我处理</div>
          </div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--red"><el-icon><Warning /></el-icon></div>
          <div>
            <div class="stats__value">{{ anomalyCount }}</div>
            <div class="stats__label">其中 AI 异常</div>
          </div>
        </div>
      </el-card>
      <el-card class="stats__card" shadow="never">
        <div class="stats__body">
          <div class="stats__icon stats__icon--green"><el-icon><Check /></el-icon></div>
          <div>
            <div class="stats__value">{{ passedCount }}</div>
            <div class="stats__label">我已通过</div>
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
        <el-select v-model="filters.aiOverall" class="toolbar__select" @change="search">
          <el-option v-for="o in AI_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-select
          v-if="semesters.length > 1"
          v-model="filters.semesterId"
          placeholder="学期"
          clearable
          class="toolbar__select"
          @change="search"
        >
          <el-option v-for="s in semesters" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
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
        <el-table-column label="申报人" width="150" fixed="left">
          <template #default="{ row }">
            <div class="cell__primary">{{ row.studentName ?? '—' }}</div>
            <div class="cell__sub">{{ row.studentNo }}</div>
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
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="stateTagType(row.state)" size="small">{{ row.stateText ?? row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row.id)">详情</el-button>
            <template v-if="row.state === 'TEACHER_PENDING'">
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
            ? '通过后该记录将进入学院审核环节。'
            : '驳回后学生可修改材料重新提交，本次审核意见将展示给学生。'
        }}
      </p>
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
        <el-button
          :type="auditAction === 'PASS' ? 'primary' : 'danger'"
          :loading="auditing"
          @click="confirmAudit"
        >
          {{ auditAction === 'PASS' ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="submitOpen" title="提交本班审核结果至学院" width="460px">
      <p class="audit__hint">
        提交后本班已通过的 <strong>{{ passedCount }}</strong> 条申报将推送给学院审核；已驳回的记录不会被推送。提交后不可再回改。
      </p>
      <template #footer>
        <el-button @click="submitOpen = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="confirmSubmit">确认提交</el-button>
      </template>
    </el-dialog>

    <ApplicationDetailDrawer ref="drawerRef" v-model:open="drawerOpen" :application-id="detailId" show-applicant>
      <template #actions="{ detail }">
        <div v-if="detail.application.state === 'TEACHER_PENDING'" class="toolbar-group">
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
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 24px;
  border-radius: 12px;
  color: #fff;
  background: linear-gradient(120deg, #0958d9 0%, #1677ff 55%, #4096ff 100%);
  box-shadow: 0 6px 18px rgb(9 88 217 / 22%);
}
.hero__main { flex: 1; min-width: 0; }
.hero__label { font-size: 12px; letter-spacing: 1px; opacity: 0.85; }
.hero__title { margin: 4px 0 8px; font-size: 22px; font-weight: 600; color: #fff; }
.hero__meta { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; font-size: 13px; opacity: 0.95; }
.hero__tag { margin: 0; }
.notice { margin-top: 16px; border-radius: 10px; }
.stats { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin: 16px 0; }
.stats__card { border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.stats__body { display: flex; align-items: center; gap: 14px; }
.stats__icon { display: flex; align-items: center; justify-content: center; width: 44px; height: 44px; border-radius: 10px; font-size: 20px; }
.stats__icon--blue { color: #1677ff; background: #e6f4ff; }
.stats__icon--red { color: #cf1322; background: #fff1f0; }
.stats__icon--green { color: #389e0d; background: #f6ffed; }
.stats__value { font-size: 22px; font-weight: 600; line-height: 1.2; }
.stats__label { font-size: 13px; color: rgb(0 0 0 / 45%); }
.toolbar, .table-card { border-radius: 10px; box-shadow: 0 1px 4px rgb(0 0 0 / 6%) !important; border: none; }
.toolbar { margin-bottom: 16px; }
.toolbar__inner { display: flex; flex-wrap: wrap; gap: 12px; }
.toolbar__search { flex: 1 1 260px; max-width: 380px; }
.toolbar__select { width: 160px; }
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
.slide-up-enter-active, .slide-up-leave-active { transition: opacity 0.2s, transform 0.2s; }
.slide-up-enter-from, .slide-up-leave-to { opacity: 0; transform: translateY(12px); }
.audit__hint { font-size: 13px; color: rgb(0 0 0 / 65%); }
.audit__list { margin: 12px 0 0; padding: 10px 12px; list-style: none; background: #fafafa; border-radius: 8px; max-height: 180px; overflow: auto; }
.audit__list li { display: flex; justify-content: space-between; gap: 12px; font-size: 12px; line-height: 1.9; }
.audit__list-name { color: rgb(0 0 0 / 65%); flex: 0 0 auto; }
.audit__list-comp { color: rgb(0 0 0 / 88%); text-align: right; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.audit__list-more { color: rgb(0 0 0 / 45%); justify-content: flex-end; }
.audit__remark { margin-top: 12px; }
.audit__done { font-size: 13px; color: rgb(0 0 0 / 45%); }
:deep(.row-anomaly td:first-child) { box-shadow: inset 3px 0 0 #ff4d4f; }
@media (max-width: 768px) {
  .hero { flex-direction: column; align-items: flex-start; gap: 16px; }
  .stats { grid-template-columns: 1fr; }
}
</style>
