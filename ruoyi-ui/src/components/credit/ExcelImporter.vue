<script setup>
import { computed, ref } from 'vue'
import { Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import { ApiError } from '@/api/credit/http'

const props = defineProps({
  action: {
    type: Function,
    required: true,
  },
  hint: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['done'])

const uploading = ref(false)
const open = ref(false)
const result = ref(null)

const summary = computed(() => {
  const r = result.value
  return r ? `共 ${r.total} 行，成功 ${r.success} 行，失败 ${r.failed} 行` : ''
})

async function startUpload(file) {
  uploading.value = true
  try {
    result.value = await props.action(file)
    open.value = true
    emit('done')
  } catch (e) {
    ElMessage.error(e instanceof ApiError ? e.message : '导入失败，请稍后重试')
  } finally {
    uploading.value = false
  }
}

function beforeUpload(file) {
  void startUpload(file)
  return false
}
</script>

<template>
  <span class="importer">
    <el-upload :before-upload="beforeUpload" :show-file-list="false" accept=".xlsx,.xls">
      <el-button :loading="uploading" :icon="Upload">批量导入</el-button>
    </el-upload>
    <span v-if="hint" class="importer__hint">{{ hint }}</span>

    <el-dialog v-model="open" title="导入结果" width="640px">
      <p class="importer__summary">{{ summary }}</p>
      <el-table
        v-if="result && result.errors?.length"
        :data="result.errors"
        size="small"
        max-height="320"
        row-key="row"
      >
        <el-table-column prop="row" label="行号" width="72" />
        <el-table-column prop="key" label="标识" width="140" />
        <el-table-column label="错误码" width="88">
          <template #default="{ row }">{{ row.code ?? '—' }}</template>
        </el-table-column>
        <el-table-column prop="message" label="原因" />
      </el-table>
      <p v-else class="importer__ok">全部导入成功</p>
    </el-dialog>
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
