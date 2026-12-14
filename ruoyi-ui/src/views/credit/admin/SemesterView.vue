<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as catalog from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import { useAuthStore } from '@/store/modules/creditAuth'

const auth = useAuthStore()
const canReopen = computed(() => auth.role === 'STUDENT_AFFAIRS_ADMIN')

const loading = ref(false)
const rows = ref([])
const statusFilter = ref(undefined)

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({
  name: '',
  range: [],
})

const rules = {
  name: [
    { required: true, message: '请输入学期名称', trigger: 'blur' },
    { max: 50, message: '不超过 50 字', trigger: 'blur' },
  ],
  range: [{ required: true, message: '请选择申报开始与截止时间', trigger: 'change' }],
}

const current = computed(() => rows.value.find((r) => r.current) ?? null)

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

function statusText(status) {
  return catalog.SEMESTER_STATUS_OPTIONS.find((o) => o.value === status)?.label ?? status
}

async function load() {
  loading.value = true
  try {
    rows.value = await catalog.listSemesters(statusFilter.value)
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  form.range = []
  modalOpen.value = true
}

function openEdit(record) {
  editingId.value = record.id
  form.name = record.name
  form.range = [record.startDate, record.endDate]
  modalOpen.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || !Array.isArray(form.range) || form.range.length !== 2) return
  const payload = {
    name: form.name.trim(),
    startDate: form.range[0],
    endDate: form.range[1],
  }
  saving.value = true
  try {
    if (editingId.value === null) {
      await catalog.createSemester(payload)
      ElMessage.success('新增成功')
    } else {
      await catalog.updateSemester(editingId.value, payload)
      ElMessage.success('保存成功')
    }
    modalOpen.value = false
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    saving.value = false
  }
}

async function switchChannel(record, open) {
  try {
    await catalog.switchSemesterChannel(record.id, open ? 'OPEN' : 'CLOSED')
    ElMessage.success(open ? '申报通道已开启' : '申报通道已关闭')
  } catch (e) {
    ElMessage.error(errText(e))
  }
  await load()
}

const reopenOpen = ref(false)
const reopenTarget = ref(null)
const reopenReason = ref('')
const reopening = ref(false)

function openReopen(record) {
  reopenTarget.value = record
  reopenReason.value = ''
  reopenOpen.value = true
}

async function confirmReopen() {
  const target = reopenTarget.value
  if (target === null) return
  reopening.value = true
  try {
    await catalog.reopenSemester(target.id, reopenReason.value.trim() || undefined)
    ElMessage.success('学期已重新开启')
    reopenOpen.value = false
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    reopening.value = false
  }
}

async function archive(record) {
  try {
    await catalog.archiveSemester(record.id)
    ElMessage.success('已归档')
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>学期管理</span>
          <div class="toolbar-group">
            <el-select v-model="statusFilter" placeholder="状态" style="width: 120px" clearable @change="load">
              <el-option v-for="o in catalog.SEMESTER_STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
            <el-button @click="load">刷新</el-button>
            <el-button type="primary" :icon="Plus" @click="openCreate">新增学期</el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-if="current"
        :type="current.writable ? 'success' : 'warning'"
        show-icon
        :closable="false"
        class="semester-banner"
        :title="`当前学期：${current.name}（${current.startDate} ~ ${current.endDate}）`"
      >
        <template #default>
          <span v-if="current.writable">申报通道开启中，学生可提交、修改与重提申报。</span>
          <span v-else-if="current.channelStatus === 'CLOSED'">申报通道已关闭，学生写操作将被拒绝。</span>
          <span v-else>当前不在申报周期内，学生写操作将被拒绝。</span>
        </template>
      </el-alert>

      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column prop="name" label="学期名称" />
        <el-table-column label="申报周期" width="240">
          <template #default="{ row }">
            {{ row.startDate }} ~ {{ row.endDate }}
            <el-tag v-if="row.current" type="success" size="small" class="semester-now">当前</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="申报通道" width="120">
          <template #default="{ row }">
            <span class="status-dot" :class="row.channelStatus === 'OPEN' ? 'is-open' : 'is-closed'" />
            {{ row.channelStatus === 'OPEN' ? '开启' : '关闭' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'primary' : row.status === 'LOCKED' ? 'warning' : 'info'" size="small">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'ACTIVE'">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-popconfirm
                :title="
                  row.channelStatus === 'OPEN'
                    ? '关闭后学生无法提交、修改、重提申报。确认关闭申报通道？'
                    : '开启后学生可在申报周期内提交申报。确认开启申报通道？'
                "
                confirm-button-text="确认"
                cancel-button-text="取消"
                @confirm="switchChannel(row, row.channelStatus === 'CLOSED')"
              >
                <template #reference>
                  <el-button link :type="row.channelStatus === 'OPEN' ? 'danger' : 'primary'" size="small">
                    {{ row.channelStatus === 'OPEN' ? '关闭通道' : '开启通道' }}
                  </el-button>
                </template>
              </el-popconfirm>
            </template>
            <template v-else-if="row.status === 'LOCKED'">
              <el-button v-if="canReopen" link type="primary" size="small" @click="openReopen(row)">重新开启</el-button>
              <el-popconfirm
                title="归档后该学期将退出日常列表的活跃流转，仅作历史留存。确认归档？"
                confirm-button-text="归档"
                cancel-button-text="取消"
                @confirm="archive(row)"
              >
                <template #reference>
                  <el-button link type="primary" size="small">归档</el-button>
                </template>
              </el-popconfirm>
            </template>
            <span v-else class="semester-na">—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="reopenOpen" title="重新开启学期" width="480px">
      <el-alert
        type="warning"
        show-icon
        :closable="false"
        class="semester-banner"
        title="重新开启后该学期恢复为「进行中」"
        description="学生可在申报周期与通道允许时提交、修改、重提申报，各级审核恢复流转；已被学院确认并推送学生处的记录保持原状态不变。"
      />
      <p v-if="reopenTarget" class="semester-reopen-target">
        待开启：{{ reopenTarget.name }}（{{ reopenTarget.startDate }} ~ {{ reopenTarget.endDate }}）
      </p>
      <el-input
        v-model="reopenReason"
        type="textarea"
        :rows="3"
        :maxlength="200"
        show-word-limit
        placeholder="重新开启原因（选填，仅用于后台留痕）"
      />
      <template #footer>
        <el-button @click="reopenOpen = false">取消</el-button>
        <el-button type="primary" :loading="reopening" @click="confirmReopen">确认开启</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="modalOpen" :title="editingId === null ? '新增学期' : '编辑学期'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="学期名称" prop="name">
          <el-input v-model="form.name" placeholder="如：2025-2026 学年第一学期" clearable />
        </el-form-item>
        <el-form-item label="申报周期" prop="range">
          <el-date-picker
            v-model="form.range"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="~"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :clearable="false"
            style="width: 100%"
          />
          <div class="semester-extra">仅周期内的证书可申报；超出截止时间系统自动关闭申报入口</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modalOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.card-head { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; }
.semester-banner { margin-bottom: 16px; }
.semester-now { margin-left: 8px; }
.semester-na { color: rgba(0, 0, 0, 0.45); }
.semester-reopen-target { margin: 0 0 8px; color: rgba(0, 0, 0, 0.65); }
.semester-extra { margin-top: 4px; font-size: 12px; color: rgba(0, 0, 0, 0.45); }
.status-dot { display: inline-block; width: 6px; height: 6px; border-radius: 50%; margin-right: 6px; vertical-align: middle; }
.status-dot.is-open { background: #1677ff; }
.status-dot.is-closed { background: #bfbfbf; }
</style>
