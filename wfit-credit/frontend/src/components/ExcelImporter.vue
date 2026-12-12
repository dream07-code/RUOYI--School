<script setup lang="ts">
import { computed, ref } from 'vue'
import { UploadOutlined } from '@ant-design/icons-vue'
import { Button, Modal, Table, Upload, message, type TableColumnsType } from 'ant-design-vue'

import { ApiError } from '@/api/http'
import type { ImportResult } from '@/types/api'

const props = defineProps<{
  /** 执行导入的接口调用 */
  action: (file: File) => Promise<ImportResult>
  /** 模板列说明，展示在导入按钮旁 */
  hint?: string
}>()

const emit = defineEmits<{ done: [] }>()

const uploading = ref(false)
const open = ref(false)
const result = ref<ImportResult | null>(null)

const columns: TableColumnsType = [
  { title: '行号', dataIndex: 'row', width: 72 },
  { title: '标识', dataIndex: 'key', width: 140 },
  { title: '错误码', dataIndex: 'code', width: 88 },
  { title: '原因', dataIndex: 'message' },
]

const summary = computed(() => {
  const r = result.value
  return r ? `共 ${r.total} 行，成功 ${r.success} 行，失败 ${r.failed} 行` : ''
})

async function startUpload(file: File): Promise<void> {
  uploading.value = true
  try {
    result.value = await props.action(file)
    open.value = true
    emit('done')
  } catch (e) {
    message.error(e instanceof ApiError ? e.message : '导入失败，请稍后重试')
  } finally {
    uploading.value = false
  }
}

/** 返回 false 阻止 Upload 自行提交，改由接口封装统一携带 token 与错误处理 */
function beforeUpload(file: File): boolean {
  void startUpload(file)
  return false
}
</script>

<template>
  <span class="importer">
    <Upload :before-upload="beforeUpload" :show-upload-list="false" accept=".xlsx,.xls">
      <Button :loading="uploading">
        <template #icon><UploadOutlined /></template>
        批量导入
      </Button>
    </Upload>
    <span v-if="hint" class="importer__hint">{{ hint }}</span>

    <Modal v-model:open="open" title="导入结果" :footer="null" width="640px">
      <p class="importer__summary">{{ summary }}</p>
      <Table
        v-if="result && result.errors.length"
        :columns="columns"
        :data-source="result.errors"
        :pagination="false"
        :scroll="{ y: 320 }"
        size="small"
        row-key="row"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'code'">{{ record.code ?? '—' }}</template>
        </template>
      </Table>
      <p v-else class="importer__ok">全部导入成功</p>
    </Modal>
  </span>
</template>

<style scoped>
.importer {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.importer__hint {
  color: rgba(0, 0, 0, 0.45);
  font-size: 12px;
}

.importer__summary {
  margin-bottom: 12px;
}

.importer__ok {
  color: #52c41a;
  margin: 0;
}
</style>
