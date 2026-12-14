<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as baseData from '@/api/credit/baseData'
import { listSemesterOptions } from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import ExcelImporter from '@/components/credit/ExcelImporter.vue'
import { useAuthStore } from '@/store/modules/creditAuth'
import { formatCredit } from '@/utils/credit/application'

const auth = useAuthStore()
const showCredits = computed(
  () => auth.role === 'TEACHER' || auth.role === 'COLLEGE_ADMIN' || auth.role === 'STUDENT_AFFAIRS_ADMIN',
)
const showCollegeFilter = computed(() => auth.role === 'STUDENT_AFFAIRS_ADMIN' || auth.role === 'SYSTEM_ADMIN')
const canImport = computed(() => auth.role !== 'COLLEGE_ADMIN')

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const colleges = ref([])
const classes = ref([])
const semesters = ref([])
const appliedSemesterId = ref(undefined)

const creditOrderOptions = [
  { value: 'default', label: '默认（按学号）' },
  { value: 'ascend', label: '学分从低到高' },
  { value: 'descend', label: '学分从高到低' },
]

const filters = reactive({
  collegeId: undefined,
  classId: undefined,
  semesterId: undefined,
  creditOrder: 'default',
  grade: undefined,
  studentNo: '',
  name: '',
  major: '',
})

const drawerOpen = ref(false)
const selectedStudent = ref(null)
const creditDetail = ref(null)
const detailLoading = ref(false)
const detailError = ref('')
const detailSemesterId = ref(undefined)
let listRequest = 0
let detailRequest = 0

const semesterOptions = computed(() => semesters.value.map((s) => ({ label: s.name, value: s.id })))
const scopeClasses = computed(() => classes.value.filter((c) => !filters.collegeId || c.collegeId === filters.collegeId))
const gradeOptions = computed(() =>
  [...new Set(scopeClasses.value.map((c) => c.grade))].sort().reverse().map((grade) => ({ label: grade, value: grade })),
)
const classOptions = computed(() =>
  scopeClasses.value.filter((c) => !filters.grade || c.grade === filters.grade).map((c) => ({ label: c.name, value: c.id })),
)
const detailSemesterLabel = computed(() =>
  semesterOptions.value.find((option) => option.value === detailSemesterId.value)?.label ?? '全部申报周期',
)

function errText(error) {
  return error instanceof ApiError ? error.message : '操作失败，请稍后重试'
}

async function load() {
  const request = ++listRequest
  const semesterId = filters.semesterId
  loading.value = true
  try {
    const result = await baseData.pageStudents({
      page: page.value,
      size: size.value,
      collegeId: filters.collegeId,
      classId: filters.classId,
      semesterId,
      creditAscending: filters.creditOrder === 'default' ? undefined : filters.creditOrder === 'ascend',
      grade: filters.grade,
      studentNo: filters.studentNo.trim() || undefined,
      name: filters.name.trim() || undefined,
      major: filters.major.trim() || undefined,
    })
    if (request === listRequest) {
      rows.value = result.list
      total.value = result.total
      appliedSemesterId.value = semesterId
    }
  } catch (error) {
    if (request === listRequest) ElMessage.error(errText(error))
  } finally {
    if (request === listRequest) loading.value = false
  }
}

async function loadOptions() {
  try {
    const [availableClasses, availableColleges, availableSemesters] = await Promise.all([
      baseData.studentClassOptions(),
      showCollegeFilter.value ? baseData.listColleges() : Promise.resolve([]),
      showCredits.value ? listSemesterOptions() : Promise.resolve([]),
    ])
    classes.value = availableClasses
    colleges.value = availableColleges
    semesters.value = availableSemesters
  } catch (error) {
    ElMessage.error(errText(error))
  }
}

function search() {
  page.value = 1
  void load()
}

function reset() {
  Object.assign(filters, {
    collegeId: undefined,
    classId: undefined,
    semesterId: undefined,
    grade: undefined,
    studentNo: '',
    name: '',
    major: '',
    creditOrder: 'default',
  })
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

async function loadCredits() {
  if (!selectedStudent.value) return
  const request = ++detailRequest
  detailError.value = ''
  detailLoading.value = true
  try {
    const result = await baseData.studentCredits(selectedStudent.value.id, detailSemesterId.value)
    if (request === detailRequest) creditDetail.value = result
  } catch (error) {
    if (request === detailRequest) detailError.value = errText(error)
  } finally {
    if (request === detailRequest) detailLoading.value = false
  }
}

function openCredits(studentId) {
  const student = rows.value.find((row) => row.id === studentId)
  if (!student) return
  selectedStudent.value = student
  detailSemesterId.value = appliedSemesterId.value
  creditDetail.value = null
  drawerOpen.value = true
  void loadCredits()
}

watch(
  () => filters.collegeId,
  () => {
    filters.classId = undefined
    filters.grade = undefined
  },
)
watch(
  () => filters.grade,
  () => {
    if (!classOptions.value.some((option) => option.value === filters.classId)) filters.classId = undefined
  },
)

onMounted(() => Promise.all([loadOptions(), load()]))
</script>

<template>
  <div class="page-container">
    <el-card class="student-card" shadow="never">
      <template #header>
        <div class="card-head">
          <span>{{ showCredits ? '学生与学分' : '学生管理' }}</span>
          <ExcelImporter
            v-if="canImport"
            :action="baseData.importStudents"
            hint="模板列：学院、专业、班级、姓名、学号（班级需先在班级管理中创建）"
            @done="load"
          />
        </div>
      </template>

      <el-form :model="filters" label-position="top" @submit.prevent="search">
        <div class="student-filters">
          <el-form-item label="姓名">
            <el-input v-model="filters.name" placeholder="按姓名搜索" clearable />
          </el-form-item>
          <el-form-item label="学号">
            <el-input v-model="filters.studentNo" placeholder="按学号搜索" clearable />
          </el-form-item>
          <el-form-item v-if="showCollegeFilter" label="学院">
            <el-select v-model="filters.collegeId" placeholder="全部学院" clearable style="width: 100%">
              <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="年级">
            <el-select v-model="filters.grade" placeholder="全部年级" clearable style="width: 100%">
              <el-option v-for="g in gradeOptions" :key="g.value" :label="g.label" :value="g.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="班级">
            <el-select v-model="filters.classId" placeholder="全部班级" filterable clearable style="width: 100%">
              <el-option v-for="c in classOptions" :key="c.value" :label="c.label" :value="c.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="专业">
            <el-input v-model="filters.major" placeholder="按专业搜索" clearable />
          </el-form-item>
          <el-form-item v-if="showCredits" label="申报周期">
            <el-select v-model="filters.semesterId" placeholder="全部申报周期" clearable style="width: 100%">
              <el-option v-for="s in semesterOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
        </div>

        <div class="student-actions">
          <el-form-item v-if="showCredits" label="学分排序" class="sort-filter">
            <el-select v-model="filters.creditOrder" style="width: 100%">
              <el-option v-for="o in creditOrderOptions" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
          </el-form-item>
          <div class="toolbar-group">
            <el-button type="primary" native-type="submit" :icon="Search" :loading="loading">查询</el-button>
            <el-button :icon="Refresh" @click="reset">重置</el-button>
          </div>
        </div>
      </el-form>

      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="没有符合条件的学生">
        <el-table-column prop="name" label="姓名" width="96" show-overflow-tooltip />
        <el-table-column v-if="showCredits" label="已认定学分" width="112" align="right">
          <template #default="{ row }">
            <span class="credit-value">{{ formatCredit(row.totalCredit) }}</span>
            <span class="credit-count">{{ row.recognizedCount }} 项认定</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" width="135" />
        <el-table-column prop="collegeName" label="学院" />
        <el-table-column prop="grade" label="年级" width="85" />
        <el-table-column prop="className" label="班级" />
        <el-table-column prop="major" label="专业" />
        <el-table-column v-if="showCredits" label="认定明细" width="92" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openCredits(row.id)">查看</el-button>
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

    <el-drawer
      v-model="drawerOpen"
      size="min(860px, 100vw)"
      :title="selectedStudent ? `${selectedStudent.name}的认定明细` : '认定明细'"
    >
      <template v-if="selectedStudent">
        <div class="student-profile">
          <span>学号 {{ selectedStudent.studentNo }}</span>
          <span>{{ selectedStudent.collegeName }} · {{ selectedStudent.className }}</span>
          <span>{{ selectedStudent.major }}</span>
        </div>
        <el-skeleton v-if="detailLoading" animated :rows="6" />
        <el-alert v-else-if="detailError" type="error" :title="detailError" show-icon :closable="false">
          <template #default>
            <el-button size="small" @click="loadCredits">重试</el-button>
          </template>
        </el-alert>
        <template v-else-if="creditDetail">
          <div class="credit-summary">
            <span>{{ detailSemesterLabel }}</span>
            <strong>{{ formatCredit(creditDetail.totalCredit) }} 学分</strong>
            <span>{{ creditDetail.items.length }} 项已认定</span>
          </div>
          <el-table :data="creditDetail.items" size="small" empty-text="所选周期暂无学生处认定记录">
            <el-table-column prop="competitionName" label="项目或竞赛" min-width="200" />
            <el-table-column label="认定学分" width="96" align="right" sortable prop="finalCredit">
              <template #default="{ row }"><span class="credit-value">{{ formatCredit(row.finalCredit) }}</span></template>
            </el-table-column>
            <el-table-column label="级别与结果" width="112">
              <template #default="{ row }">
                <template v-if="!row.directGrant">
                  <div>{{ row.competitionLevel }}</div>
                  <div>{{ row.awardLevel }}</div>
                </template>
                <span v-else>—</span>
              </template>
            </el-table-column>
            <el-table-column label="本人角色" width="85">
              <template #default="{ row }">{{ row.directGrant ? '—' : row.position }}</template>
            </el-table-column>
            <el-table-column label="日期" width="130">
              <template #default="{ row }">{{ row.directGrant ? `入账 ${row.awardTime}` : row.awardTime }}</template>
            </el-table-column>
            <el-table-column prop="semesterName" label="申报周期" width="130" />
          </el-table>
        </template>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.card-head { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; }
.student-filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 144px), 1fr)); gap: 0 16px; }
.student-filters :deep(.el-form-item) { margin-bottom: 12px; }
.student-actions { display: flex; align-items: flex-end; flex-wrap: wrap; gap: 12px; margin-bottom: 20px; }
.student-actions .sort-filter { width: 176px; margin-bottom: 0; }
.credit-value { font-weight: 600; font-variant-numeric: tabular-nums; }
.credit-count { display: block; font-size: 12px; color: rgb(0 0 0 / 65%); }
.student-profile, .credit-summary { display: flex; align-items: baseline; flex-wrap: wrap; gap: 8px 16px; margin-bottom: 16px; }
.student-profile { color: rgb(0 0 0 / 65%); }
.credit-summary { padding: 12px 16px; border-radius: 8px; background: #f5f8ff; }
.credit-summary strong { font-size: 20px; font-variant-numeric: tabular-nums; }
@media (max-width: 575px) {
  .student-filters { grid-template-columns: repeat(2, minmax(0, 1fr)); column-gap: 12px; }
}
</style>
