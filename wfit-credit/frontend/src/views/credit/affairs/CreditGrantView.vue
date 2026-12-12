<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { DownloadOutlined, InboxOutlined } from '@ant-design/icons-vue'
import {
  Alert,
  Button,
  Card,
  Checkbox,
  FormItem,
  Modal,
  Select,
  Table,
  Tag,
  UploadDragger,
  message,
  type TableColumnsType,
} from 'ant-design-vue'

import { listSemesterOptions } from '@/api/catalog'
import { confirmCreditGrant, previewCreditGrant } from '@/api/creditGrant'
import { downloadCreditGrantTemplate } from '@/api/export'
import { ApiError } from '@/api/http'
import type { CreditGrantPreview, CreditGrantPreviewRow, CreditGrantReceipt, Semester } from '@/types/api'
import { formatCredit } from '@/utils/application'

const semesters = ref<Semester[]>([])
const semesterId = ref<number>()
const uploading = ref(false)
const downloading = ref(false)
const confirming = ref(false)
const confirmOpen = ref(false)
const preview = ref<CreditGrantPreview | null>(null)
const receipt = ref<CreditGrantReceipt | null>(null)
const fileName = ref('')
const error = ref('')
const onlyErrors = ref(false)

const errorCount = computed(() => preview.value?.rows.filter((row) => row.error).length ?? 0)
const visibleRows = computed(() => (preview.value?.rows ?? []).filter((row) => !onlyErrors.value || row.error))

const columns: TableColumnsType<CreditGrantPreviewRow> = [
  { title: '表格行号', dataIndex: 'rowNumber', width: 100 },
  { title: '学号', dataIndex: 'studentNo', width: 150 },
  { title: '学生姓名', dataIndex: 'studentName', width: 118 },
  { title: '学院', dataIndex: 'collegeName', width: 160 },
  { title: '拟加学分', key: 'credit', dataIndex: 'credit', width: 112, align: 'right' },
  { title: '校验结果', key: 'validation', width: 250 },
]

function errorMessage(cause: unknown): string {
  return cause instanceof ApiError ? cause.message : '操作失败，请重试'
}

function clearPreview(): void {
  preview.value = null
  receipt.value = null
  fileName.value = ''
  error.value = ''
  onlyErrors.value = false
}

async function upload(file: File): Promise<void> {
  if (semesterId.value === undefined || uploading.value || confirming.value) return
  clearPreview()
  if (!/\.xlsx?$/i.test(file.name)) {
    error.value = '请上传 .xlsx 或 .xls 表格'
    return
  }
  fileName.value = file.name
  uploading.value = true
  try {
    preview.value = await previewCreditGrant(file, semesterId.value)
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    uploading.value = false
  }
}

function beforeUpload(file: File): boolean {
  void upload(file)
  return false
}

async function confirm(): Promise<void> {
  const batchId = preview.value?.batchId
  if (!batchId || confirming.value || receipt.value) return
  confirming.value = true
  error.value = ''
  try {
    receipt.value = await confirmCreditGrant(batchId)
    confirmOpen.value = false
  } catch (cause) {
    error.value = errorMessage(cause)
    confirmOpen.value = false
  } finally {
    confirming.value = false
  }
}

async function downloadTemplate(): Promise<void> {
  downloading.value = true
  try {
    await downloadCreditGrantTemplate()
  } catch (cause) {
    message.error(errorMessage(cause))
  } finally {
    downloading.value = false
  }
}

onMounted(async () => {
  try {
    semesters.value = await listSemesterOptions()
    semesterId.value = semesters.value[0]?.id
    if (semesterId.value === undefined) error.value = '请先在学期管理中设置申报周期'
  } catch (cause) {
    error.value = errorMessage(cause)
  }
})
</script>

<template>
  <div class="page-container grant-page">
    <Card title="批量加分">
      <template #extra>
        <Button :loading="downloading" @click="downloadTemplate">
          <template #icon><DownloadOutlined /></template>
          下载模板
        </Button>
      </template>

      <div class="grant-period">
        <FormItem label="申报周期" html-for="grant-semester">
          <Select
            id="grant-semester"
            v-model:value="semesterId"
            :options="semesters.map((semester) => ({ label: semester.name, value: semester.id }))"
            :disabled="uploading || confirming"
            placeholder="选择申报周期"
            @change="clearPreview"
          />
        </FormItem>
      </div>

      <UploadDragger
        accept=".xlsx,.xls"
        :show-upload-list="false"
        :disabled="semesterId === undefined || uploading || confirming"
        :before-upload="beforeUpload"
      >
        <InboxOutlined class="grant-upload-icon" />
        <p class="grant-upload-title">{{ uploading ? '正在读取表格…' : '点击或拖拽上传表格' }}</p>
        <p class="grant-hint">表格只需填写「学号」和「分数」两列</p>
      </UploadDragger>
      <p v-if="fileName" class="grant-file" :title="fileName">{{ fileName }}</p>
      <Alert v-if="error" class="grant-alert" :message="error" type="error" show-icon />
    </Card>

    <Card v-if="preview" title="加分预览" class="grant-preview">
      <Alert
        v-if="receipt"
        type="success"
        :message="`已为 ${receipt.studentCount} 名学生入账，共 ${formatCredit(receipt.totalCredit)} 学分`"
        show-icon
      />
      <Alert
        v-else-if="errorCount"
        type="warning"
        :message="`有 ${errorCount} 行需要修改，修正表格后重新上传`"
        show-icon
      />

      <div class="grant-preview-meta">
        <span>{{ preview.semesterName }}</span>
        <span>{{ preview.rows.length }} 行</span>
        <span>拟加学分 <strong>{{ formatCredit(preview.totalCredit) }}</strong></span>
        <Checkbox v-if="errorCount" v-model:checked="onlyErrors" class="grant-errors">只看错误</Checkbox>
      </div>

      <Table
        :columns="columns"
        :data-source="visibleRows"
        :pagination="{ pageSize: 15, showSizeChanger: false }"
        :scroll="{ x: 890 }"
        size="middle"
        row-key="rowNumber"
      >
        <template #bodyCell="{ column, record }">
          <span v-if="column.key === 'credit'" class="grant-credit">{{ formatCredit(record.credit) }}</span>
          <template v-else-if="column.key === 'validation'">
            <span v-if="record.error" class="grant-error">{{ record.error }}</span>
            <Tag v-else :color="receipt ? 'green' : 'blue'">{{ receipt ? '已入账' : '已匹配' }}</Tag>
          </template>
        </template>
      </Table>

      <div v-if="!receipt" class="grant-actions">
        <Button type="primary" :disabled="!preview.batchId" @click="confirmOpen = true">
          确认加分
        </Button>
      </div>
    </Card>

    <Modal
      v-model:open="confirmOpen"
      title="确认入账"
      ok-text="确认加分"
      cancel-text="返回核对"
      :confirm-loading="confirming"
      :mask-closable="false"
      :closable="!confirming"
      :keyboard="!confirming"
      :cancel-button-props="{ disabled: confirming }"
      @ok="confirm"
    >
      <p v-if="preview">
        将向「{{ preview.semesterName }}」的 {{ preview.rows.length }} 名学生增加
        <strong>{{ formatCredit(preview.totalCredit) }} 学分</strong>。学分将在确认后计入学生总分。
      </p>
    </Modal>
  </div>
</template>

<style scoped>
.grant-page {
  max-width: 1240px;
  margin-inline: auto;
}

.grant-period {
  max-width: 340px;
}

.grant-upload-icon {
  font-size: 28px;
  color: #1677ff;
}

.grant-upload-title {
  margin: 8px 0 4px;
  font-weight: 600;
}

.grant-hint {
  margin: 0;
  color: rgb(0 0 0 / 65%);
}

.grant-file,
.grant-alert,
.grant-preview {
  margin-top: 16px;
}

.grant-file {
  margin-bottom: 0;
  overflow-wrap: anywhere;
}

.grant-preview-meta {
  display: flex;
  gap: 8px 20px;
  flex-wrap: wrap;
  align-items: center;
  margin: 16px 0;
}

.grant-errors {
  margin-inline-start: auto;
}

.grant-credit {
  font-variant-numeric: tabular-nums;
}

.grant-error {
  color: #b42318;
}

.grant-actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}
</style>
