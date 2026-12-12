<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import {
  Alert,
  Badge,
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Popconfirm,
  RangePicker,
  Select,
  Space,
  Table,
  Tag,
  Textarea,
  message,
  type FormInstance,
  type TableColumnsType,
} from 'ant-design-vue'
import dayjs, { type Dayjs } from 'dayjs'

import * as catalog from '@/api/catalog'
import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import type { Semester, SemesterStatus } from '@/types/api'

const auth = useAuthStore()
/** 重新开启会重新打开学生申报与各级审核，后端只放行学生处管理员（03-api.md §2.5.7） */
const canReopen = computed(() => auth.role === 'STUDENT_AFFAIRS_ADMIN')

const loading = ref(false)
const rows = ref<Semester[]>([])
const statusFilter = ref<SemesterStatus | undefined>(undefined)

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<{ name: string; range: [Dayjs, Dayjs] | undefined }>({
  name: '',
  range: undefined,
})

const columns: TableColumnsType = [
  { title: '学期名称', dataIndex: 'name' },
  { title: '申报周期', dataIndex: 'range', width: 220 },
  { title: '申报通道', dataIndex: 'channelStatus', width: 120 },
  { title: '状态', dataIndex: 'status', width: 110 },
  { title: '操作', dataIndex: 'action', width: 190, fixed: 'right' },
]

const current = computed(() => rows.value.find((r) => r.current) ?? null)

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

function statusText(status: SemesterStatus): string {
  return catalog.SEMESTER_STATUS_OPTIONS.find((o) => o.value === status)?.label ?? status
}

async function load(): Promise<void> {
  loading.value = true
  try {
    rows.value = await catalog.listSemesters(statusFilter.value)
  } catch (e) {
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editingId.value = null
  form.name = ''
  form.range = undefined
  modalOpen.value = true
}

function openEdit(record: Semester): void {
  editingId.value = record.id
  form.name = record.name
  form.range = [dayjs(record.startDate), dayjs(record.endDate)]
  modalOpen.value = true
}

async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  const range = form.range as [Dayjs, Dayjs]
  const payload = {
    name: form.name.trim(),
    startDate: range[0].format('YYYY-MM-DD'),
    endDate: range[1].format('YYYY-MM-DD'),
  }
  saving.value = true
  try {
    if (editingId.value === null) {
      await catalog.createSemester(payload)
      message.success('新增成功')
    } else {
      await catalog.updateSemester(editingId.value, payload)
      message.success('保存成功')
    }
    modalOpen.value = false
    await load()
  } catch (e) {
    message.error(errText(e))
  } finally {
    saving.value = false
  }
}

async function switchChannel(record: Semester, open: boolean): Promise<void> {
  try {
    await catalog.switchSemesterChannel(record.id, open ? 'OPEN' : 'CLOSED')
    message.success(open ? '申报通道已开启' : '申报通道已关闭')
  } catch (e) {
    message.error(errText(e))
  }
  // 成功与失败都以服务端状态为准回读，避免开关停留在乐观值
  await load()
}

const reopenOpen = ref(false)
const reopenTarget = ref<Semester | null>(null)
const reopenReason = ref('')
const reopening = ref(false)

function openReopen(record: Semester): void {
  reopenTarget.value = record
  reopenReason.value = ''
  reopenOpen.value = true
}

async function confirmReopen(): Promise<void> {
  const target = reopenTarget.value
  if (target === null) return
  reopening.value = true
  try {
    await catalog.reopenSemester(target.id, reopenReason.value.trim() || undefined)
    message.success('学期已重新开启')
    reopenOpen.value = false
    await load()
  } catch (e) {
    message.error(errText(e))
  } finally {
    reopening.value = false
  }
}

async function archive(record: Semester): Promise<void> {
  try {
    await catalog.archiveSemester(record.id)
    message.success('已归档')
    await load()
  } catch (e) {
    message.error(errText(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container">
    <Card>
      <template #title>学期管理</template>
      <template #extra>
        <Space wrap>
          <Select
            v-model:value="statusFilter"
            :options="catalog.SEMESTER_STATUS_OPTIONS"
            placeholder="状态"
            style="width: 120px"
            allow-clear
            @change="load"
          />
          <Button @click="load">刷新</Button>
          <Button type="primary" @click="openCreate">
            <template #icon><PlusOutlined /></template>
            新增学期
          </Button>
        </Space>
      </template>

      <Alert
        v-if="current"
        :type="current.writable ? 'success' : 'warning'"
        show-icon
        class="semester-banner"
      >
        <template #message>
          当前学期：{{ current.name }}（{{ current.startDate }} ~ {{ current.endDate }}）
        </template>
        <template #description>
          <span v-if="current.writable">申报通道开启中，学生可提交、修改与重提申报。</span>
          <span v-else-if="current.channelStatus === 'CLOSED'">申报通道已关闭，学生写操作将被拒绝。</span>
          <span v-else>当前不在申报周期内，学生写操作将被拒绝。</span>
        </template>
      </Alert>

      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="false"
        :scroll="{ x: 900 }"
        row-key="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'range'">
            {{ record.startDate }} ~ {{ record.endDate }}
            <Tag v-if="record.current" color="green" class="semester-now">当前</Tag>
          </template>
          <template v-else-if="column.dataIndex === 'channelStatus'">
            <Badge
              :status="record.channelStatus === 'OPEN' ? 'processing' : 'default'"
              :text="record.channelStatus === 'OPEN' ? '开启' : '关闭'"
            />
          </template>
          <template v-else-if="column.dataIndex === 'status'">
            <Tag :color="record.status === 'ACTIVE' ? 'blue' : record.status === 'LOCKED' ? 'orange' : 'default'">
              {{ statusText(record.status) }}
            </Tag>
          </template>
          <template v-else-if="column.dataIndex === 'action'">
            <Space>
              <template v-if="record.status === 'ACTIVE'">
                <Button type="link" size="small" @click="openEdit(record as Semester)">编辑</Button>
                <Popconfirm
                  :title="
                    record.channelStatus === 'OPEN'
                      ? '关闭后学生无法提交、修改、重提申报。确认关闭申报通道？'
                      : '开启后学生可在申报周期内提交申报。确认开启申报通道？'
                  "
                  ok-text="确认"
                  cancel-text="取消"
                  @confirm="switchChannel(record as Semester, record.channelStatus === 'CLOSED')"
                >
                  <Button type="link" size="small" :danger="record.channelStatus === 'OPEN'">
                    {{ record.channelStatus === 'OPEN' ? '关闭通道' : '开启通道' }}
                  </Button>
                </Popconfirm>
              </template>
              <template v-else-if="record.status === 'LOCKED'">
                <Button
                  v-if="canReopen"
                  type="link"
                  size="small"
                  @click="openReopen(record as Semester)"
                >
                  重新开启
                </Button>
                <Popconfirm
                  title="归档后该学期将退出日常列表的活跃流转，仅作历史留存。确认归档？"
                  ok-text="归档"
                  cancel-text="取消"
                  @confirm="archive(record as Semester)"
                >
                  <Button type="link" size="small">归档</Button>
                </Popconfirm>
              </template>
              <span v-else class="semester-na">—</span>
            </Space>
          </template>
        </template>
      </Table>
    </Card>

    <Modal
      v-model:open="reopenOpen"
      title="重新开启学期"
      :confirm-loading="reopening"
      ok-text="确认开启"
      cancel-text="取消"
      @ok="confirmReopen"
    >
      <Alert
        type="warning"
        show-icon
        class="semester-banner"
        message="重新开启后该学期恢复为「进行中」"
        description="学生可在申报周期与通道允许时提交、修改、重提申报，各级审核恢复流转；已被学院确认并推送学生处的记录保持原状态不变。"
      />
      <p v-if="reopenTarget" class="semester-reopen-target">
        待开启：{{ reopenTarget.name }}（{{ reopenTarget.startDate }} ~ {{ reopenTarget.endDate }}）
      </p>
      <Textarea
        v-model:value="reopenReason"
        :rows="3"
        :maxlength="200"
        show-count
        placeholder="重新开启原因（选填，仅用于后台留痕）"
      />
    </Modal>

    <Modal
      v-model:open="modalOpen"
      :title="editingId === null ? '新增学期' : '编辑学期'"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submit"
    >
      <Form ref="formRef" :model="form" layout="vertical">
        <FormItem
          label="学期名称"
          name="name"
          :rules="[{ required: true, message: '请输入学期名称' }, { max: 50, message: '不超过 50 字' }]"
        >
          <Input v-model:value="form.name" placeholder="如：2025-2026 学年第一学期" allow-clear />
        </FormItem>
        <FormItem
          label="申报周期"
          name="range"
          :rules="[{ required: true, message: '请选择申报开始与截止时间' }]"
          extra="仅周期内的证书可申报；超出截止时间系统自动关闭申报入口（SPEC 5.7）"
        >
          <RangePicker v-model:value="form.range" style="width: 100%" :allow-clear="false" />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>

<style scoped>
.semester-banner {
  margin-bottom: 16px;
}

.semester-now {
  margin-left: 8px;
}

.semester-na {
  color: rgba(0, 0, 0, 0.45);
}

.semester-reopen-target {
  margin: 0 0 8px;
  color: rgba(0, 0, 0, 0.65);
}
</style>
