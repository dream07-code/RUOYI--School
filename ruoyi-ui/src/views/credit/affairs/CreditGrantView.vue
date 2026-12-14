<script setup>
import { computed, onMounted, ref } from 'vue'
import { Download, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import { listSemesterOptions } from '@/api/credit/catalog'
import { confirmCreditGrant, previewCreditGrant } from '@/api/credit/creditGrant'
import { downloadCreditGrantTemplate } from '@/api/credit/export'
import { ApiError } from '@/api/credit/http'
import { formatCredit } from '@/utils/credit/application'

const semesters = ref([])
const semesterId = ref(undefined)
const uploading = ref(false)
const downloading = ref(false)
const confirming = ref(false)
const confirmOpen = ref(false)
const preview = ref(null)
const receipt = ref(null)
const fileName = ref('')
const error = ref('')
const onlyErrors = ref(false)
const page = ref(1)
const pageSize = 15

const errorCount = computed(() => preview.value?.rows.filter((row) => row.error).length ?? 0)
const visibleRows = computed(() => (preview.value?.rows ?? []).filter((row) => !onlyErrors.value || row.error))
const pagedRows = computed(() => visibleRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function errorMessage(cause) {
  return cause instanceof ApiError ? cause.message : '操作失败，请重试'
}

function clearPreview() {
  preview.value = null
  receipt.value = null
  fileName.value = ''
  error.value = ''
  onlyErrors.value = false
  page.value = 1
}

async function upload(file) {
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

function beforeUpload(file) {
  void upload(file)
  return false
}

async function confirm() {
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

async function downloadTemplate() {
  downloading.value = true
  try {
    await downloadCreditGrantTemplate()
  } catch (cause) {
    ElMessage.error(errorMessage(cause))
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
    <el-card shadow="never">
      <template #header>
        <div class="grant-header">
          <span>批量加分</span>
          <el-button :icon="Download" :loading="downloading" @click="downloadTemplate">下载模板</el-button>
        </div>
      </template>

      <div class="grant-period">
        <el-form label-position="left" label-width="80px">
          <el-form-item label="申报周期">
            <el-select
              v-model="semesterId"
              :disabled="uploading || confirming"
              placeholder="选择申报周期"
              style="width: 100%"
              @change="clearPreview"
            >
              <el-option v-for="s in semesters" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>

      <el-upload
        drag
        accept=".xlsx,.xls"
        :show-file-list="false"
        :disabled="semesterId === undefined || uploading || confirming"
        :before-upload="beforeUpload"
      >
        <el-icon class="grant-upload-icon"><UploadFilled /></el-icon>
        <p class="grant-upload-title">{{ uploading ? '正在读取表格…' : '点击或拖拽上传表格' }}</p>
        <p class="grant-hint">表格只需填写「学号」和「分数」两列</p>
      </el-upload>
      <p v-if="fileName" class="grant-file" :title="fileName">{{ fileName }}</p>
      <el-alert v-if="error" class="grant-alert" :title="error" type="error" show-icon :closable="false" />
    </el-card>

    <el-card v-if="preview" shadow="never" class="grant-preview">
      <template #header>加分预览</template>

      <el-alert
        v-if="receipt"
        type="success"
        :title="`已为 ${receipt.studentCount} 名学生入账，共 ${formatCredit(receipt.totalCredit)} 学分`"
        show-icon
        :closable="false"
      />
      <el-alert
        v-else-if="errorCount"
        type="warning"
        :title="`有 ${errorCount} 行需要修改，修正表格后重新上传`"
        show-icon
        :closable="false"
      />

      <div class="grant-preview-meta">
        <span>{{ preview.semesterName }}</span>
        <span>{{ preview.rows.length }} 行</span>
        <span>拟加学分 <strong>{{ formatCredit(preview.totalCredit) }}</strong></span>
        <el-checkbox v-if="errorCount" v-model="onlyErrors" class="grant-errors" @change="page = 1">只看错误</el-checkbox>
      </div>

      <el-table :data="pagedRows" row-key="rowNumber">
        <el-table-column prop="rowNumber" label="表格行号" width="100" />
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="studentName" label="学生姓名" width="120" />
        <el-table-column prop="collegeName" label="学院" width="160" />
        <el-table-column label="拟加学分" width="112" align="right">
          <template #default="{ row }"><span class="grant-credit">{{ formatCredit(row.credit) }}</span></template>
        </el-table-column>
        <el-table-column label="校验结果" min-width="220">
          <template #default="{ row }">
            <span v-if="row.error" class="grant-error">{{ row.error }}</span>
            <el-tag v-else :type="receipt ? 'success' : 'primary'" size="small">{{ receipt ? '已入账' : '已匹配' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="visibleRows.length > pageSize" class="table-pagination">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="visibleRows.length"
          layout="prev, pager, next"
          background
        />
      </div>

      <div v-if="!receipt" class="grant-actions">
        <el-button type="primary" :disabled="!preview.batchId" @click="confirmOpen = true">确认加分</el-button>
      </div>
    </el-card>

    <el-dialog
      v-model="confirmOpen"
      title="确认入账"
      width="460px"
      :close-on-click-modal="false"
      :show-close="!confirming"
      :close-on-press-escape="!confirming"
    >
      <p v-if="preview">
        将向「{{ preview.semesterName }}」的 {{ preview.rows.length }} 名学生增加
        <strong>{{ formatCredit(preview.totalCredit) }} 学分</strong>。学分将在确认后计入学生总分。
      </p>
      <template #footer>
        <el-button :disabled="confirming" @click="confirmOpen = false">返回核对</el-button>
        <el-button type="primary" :loading="confirming" @click="confirm">确认加分</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.grant-page { max-width: 1240px; margin-inline: auto; }
.grant-header { display: flex; align-items: center; justify-content: space-between; }
.grant-period { max-width: 340px; }
.grant-upload-icon { font-size: 32px; color: #1677ff; }
.grant-upload-title { margin: 8px 0 4px; font-weight: 600; }
.grant-hint { margin: 0; color: rgb(0 0 0 / 65%); }
.grant-file, .grant-alert, .grant-preview { margin-top: 16px; }
.grant-file { margin-bottom: 0; overflow-wrap: anywhere; }
.grant-preview-meta { display: flex; gap: 8px 20px; flex-wrap: wrap; align-items: center; margin: 16px 0; }
.grant-errors { margin-inline-start: auto; }
.grant-credit { font-variant-numeric: tabular-nums; }
.grant-error { color: #b42318; }
.grant-actions { display: flex; justify-content: flex-end; padding-top: 12px; }
</style>
