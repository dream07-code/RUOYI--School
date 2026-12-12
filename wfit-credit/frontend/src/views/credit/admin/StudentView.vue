<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ReloadOutlined, SearchOutlined } from '@ant-design/icons-vue'
import {
  Alert,
  Button,
  Card,
  Drawer,
  Form,
  FormItem,
  Input,
  Select,
  Skeleton,
  Space,
  Table,
  message,
  type TableColumnsType,
  type TablePaginationConfig,
} from 'ant-design-vue'

import * as baseData from '@/api/baseData'
import { listSemesterOptions } from '@/api/catalog'
import { ApiError } from '@/api/http'
import ExcelImporter from '@/components/ExcelImporter.vue'
import { useAuthStore } from '@/stores/auth'
import type { College, Semester, Student, StudentClassOption, StudentCreditDetail, StudentCreditItem } from '@/types/api'
import { formatCredit } from '@/utils/application'

const auth = useAuthStore()
const showCredits = computed(
  () => auth.role === 'TEACHER' || auth.role === 'COLLEGE_ADMIN' || auth.role === 'STUDENT_AFFAIRS_ADMIN',
)
const showCollegeFilter = computed(() => auth.role === 'STUDENT_AFFAIRS_ADMIN' || auth.role === 'SYSTEM_ADMIN')
const canImport = computed(() => auth.role !== 'COLLEGE_ADMIN')

const loading = ref(false)
const rows = ref<Student[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const colleges = ref<College[]>([])
const classes = ref<StudentClassOption[]>([])
const semesters = ref<Semester[]>([])
const appliedSemesterId = ref<number>()

const creditOrderOptions = [
  { value: 'default', label: '默认（按学号）' },
  { value: 'ascend', label: '学分从低到高' },
  { value: 'descend', label: '学分从高到低' },
]

const filters = reactive({
  collegeId: undefined as number | undefined,
  classId: undefined as number | undefined,
  semesterId: undefined as number | undefined,
  creditOrder: 'default',
  grade: undefined as string | undefined,
  studentNo: '',
  name: '',
  major: '',
})

const drawerOpen = ref(false)
const selectedStudent = ref<Student | null>(null)
const creditDetail = ref<StudentCreditDetail | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const detailSemesterId = ref<number>()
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

const columns = computed<TableColumnsType<Student>>(() => [
  { title: '姓名', dataIndex: 'name', width: 88, ellipsis: true },
  ...(showCredits.value ? [{ title: '已认定学分', key: 'credit', width: 108, align: 'right' as const }] : []),
  { title: '学号', dataIndex: 'studentNo', width: 135 },
  { title: '学院', dataIndex: 'collegeName' },
  { title: '年级', dataIndex: 'grade', width: 85 },
  { title: '班级', dataIndex: 'className' },
  { title: '专业', dataIndex: 'major' },
  ...(showCredits.value ? [{
    title: '认定明细',
    key: 'details',
    width: 92,
    align: 'center' as const,
    fixed: 'right' as const,
  }] : []),
])

const creditColumns: TableColumnsType<StudentCreditItem> = [
  { title: '项目或竞赛', dataIndex: 'competitionName', width: 210 },
  {
    title: '认定学分',
    key: 'credit',
    width: 96,
    align: 'right',
    sorter: (a, b) => (a.finalCredit ?? 0) - (b.finalCredit ?? 0),
  },
  { title: '级别与结果', key: 'award', width: 112 },
  { title: '本人角色', dataIndex: 'position', width: 85 },
  { title: '日期', dataIndex: 'awardTime', width: 130 },
  { title: '申报周期', dataIndex: 'semesterName', width: 130 },
]

const pagination = computed<TablePaginationConfig>(() => ({
  current: page.value,
  pageSize: size.value,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 名学生`,
}))

function errText(error: unknown): string {
  return error instanceof ApiError ? error.message : '操作失败，请稍后重试'
}

async function load(): Promise<void> {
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
    if (request === listRequest) message.error(errText(error))
  } finally {
    if (request === listRequest) loading.value = false
  }
}

async function loadOptions(): Promise<void> {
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
    message.error(errText(error))
  }
}

function search(): void {
  page.value = 1
  void load()
}

function reset(): void {
  Object.assign(filters, {
    collegeId: undefined, classId: undefined, semesterId: undefined, grade: undefined,
    studentNo: '', name: '', major: '', creditOrder: 'default',
  })
  search()
}

function onTableChange(pag: TablePaginationConfig): void {
  page.value = pag.current ?? 1
  size.value = pag.pageSize ?? 20
  void load()
}

async function loadCredits(): Promise<void> {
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

function openCredits(studentId: number): void {
  const student = rows.value.find((row) => row.id === studentId)
  if (!student) return
  selectedStudent.value = student
  detailSemesterId.value = appliedSemesterId.value
  creditDetail.value = null
  drawerOpen.value = true
  void loadCredits()
}

watch(() => filters.collegeId, () => {
  filters.classId = undefined
  filters.grade = undefined
})
watch(() => filters.grade, () => {
  if (!classOptions.value.some((option) => option.value === filters.classId)) filters.classId = undefined
})

onMounted(() => Promise.all([loadOptions(), load()]))
</script>

<template>
  <div class="page-container">
    <Card class="student-card">
      <template #title>{{ showCredits ? '学生与学分' : '学生管理' }}</template>
      <template v-if="canImport" #extra>
        <ExcelImporter
          :action="baseData.importStudents"
          hint="模板列：学院、专业、班级、姓名、学号（班级需先在班级管理中创建）"
          @done="load"
        />
      </template>

      <Form :model="filters" layout="vertical" @finish="search">
        <div class="student-filters">
          <FormItem label="姓名" name="name">
            <Input v-model:value="filters.name" placeholder="按姓名搜索" allow-clear />
          </FormItem>
          <FormItem label="学号" name="studentNo">
            <Input v-model:value="filters.studentNo" placeholder="按学号搜索" allow-clear />
          </FormItem>
          <FormItem v-if="showCollegeFilter" label="学院" name="collegeId">
            <Select
              v-model:value="filters.collegeId"
              :options="colleges.map((c) => ({ label: c.name, value: c.id }))"
              placeholder="全部学院"
              allow-clear
            />
          </FormItem>
          <FormItem label="年级" name="grade">
            <Select v-model:value="filters.grade" :options="gradeOptions" placeholder="全部年级" allow-clear />
          </FormItem>
          <FormItem label="班级" name="classId">
            <Select
              v-model:value="filters.classId"
              :options="classOptions"
              placeholder="全部班级"
              option-filter-prop="label"
              show-search
              allow-clear
            />
          </FormItem>
          <FormItem label="专业" name="major">
            <Input v-model:value="filters.major" placeholder="按专业搜索" allow-clear />
          </FormItem>
          <FormItem v-if="showCredits" label="申报周期" name="semesterId">
            <Select
              v-model:value="filters.semesterId"
              :options="semesterOptions"
              placeholder="全部申报周期"
              allow-clear
            />
          </FormItem>
        </div>
        <div class="student-actions">
          <FormItem v-if="showCredits" label="学分排序" name="creditOrder" class="sort-filter">
            <Select v-model:value="filters.creditOrder" :options="creditOrderOptions" />
          </FormItem>
          <Space>
            <Button type="primary" html-type="submit" :loading="loading">
              <template #icon><SearchOutlined /></template>
              查询
            </Button>
            <Button @click="reset">
              <template #icon><ReloadOutlined /></template>
              重置
            </Button>
          </Space>
        </div>
      </Form>

      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        :locale="{ emptyText: '没有符合条件的学生' }"
        :scroll="{ x: showCredits ? 1030 : 790 }"
        row-key="id"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'credit'">
            <span class="credit-value">{{ formatCredit(record.totalCredit) }}</span>
            <span class="credit-count">{{ record.recognizedCount }} 项认定</span>
          </template>
          <Button
            v-else-if="column.key === 'details'"
            type="link"
            class="detail-button"
            :aria-label="`查看${record.name}的认定明细`"
            @click="openCredits(record.id)"
          >
            查看
          </Button>
        </template>
      </Table>
    </Card>

    <Drawer v-model:open="drawerOpen" width="min(860px, 100vw)" :title="selectedStudent ? selectedStudent.name + '的认定明细' : '认定明细'">
      <template v-if="selectedStudent">
        <div class="student-profile">
          <span>学号 {{ selectedStudent.studentNo }}</span>
          <span>{{ selectedStudent.collegeName }} · {{ selectedStudent.className }}</span>
          <span>{{ selectedStudent.major }}</span>
        </div>
        <Skeleton v-if="detailLoading" active />
        <Alert v-else-if="detailError" type="error" :message="detailError" show-icon>
          <template #action><Button size="small" @click="loadCredits">重试</Button></template>
        </Alert>
        <template v-else-if="creditDetail">
          <div class="credit-summary">
            <span>{{ detailSemesterLabel }}</span>
            <strong>{{ formatCredit(creditDetail.totalCredit) }} 学分</strong>
            <span>{{ creditDetail.items.length }} 项已认定</span>
          </div>
          <Table
            :columns="creditColumns"
            :data-source="creditDetail.items"
            :locale="{ emptyText: '所选周期暂无学生处认定记录' }"
            :pagination="creditDetail.items.length > 8 ? { pageSize: 8, showSizeChanger: false } : false"
            :scroll="{ x: 750 }"
            :row-key="(item: StudentCreditItem) => `${item.directGrant ? 'grant' : 'application'}-${item.id}`"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'award'">
                <template v-if="!record.directGrant">
                  <div>{{ record.competitionLevel }}</div>
                  <div>{{ record.awardLevel }}</div>
                </template>
                <span v-else>—</span>
              </template>
              <span v-else-if="column.dataIndex === 'position' && record.directGrant">—</span>
              <span v-else-if="column.dataIndex === 'awardTime' && record.directGrant">入账 {{ record.awardTime }}</span>
              <span v-else-if="column.key === 'credit'" class="credit-value">{{ formatCredit(record.finalCredit) }}</span>
            </template>
          </Table>
        </template>
      </template>
    </Drawer>
  </div>
</template>

<style scoped>
.student-filters {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 144px), 1fr));
  gap: 0 16px;
}

.student-filters :deep(.ant-form-item) {
  margin-bottom: 12px;
}

.student-actions {
  display: flex;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
}

.student-actions .sort-filter {
  width: 176px;
  margin-bottom: 0;
}

.credit-value {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.credit-count {
  display: block;
  font-size: 12px;
  color: rgb(0 0 0 / 65%);
}

.detail-button {
  padding-inline: 8px;
}

.student-profile,
.credit-summary {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-bottom: 16px;
}

.student-profile {
  color: rgb(0 0 0 / 65%);
}

.credit-summary {
  padding: 12px 16px;
  border-radius: 8px;
  background: #f5f8ff;
}

.credit-summary strong {
  font-size: 20px;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 575px) {
  .student-card :deep(.ant-card-head-wrapper) {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    padding-block: 12px;
  }

  .student-card :deep(.ant-card-head-title),
  .student-card :deep(.ant-card-extra) {
    margin-inline-start: 0;
    padding: 0;
  }

  .student-filters {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    column-gap: 12px;
  }
}
</style>
