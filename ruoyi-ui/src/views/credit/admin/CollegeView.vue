<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as baseData from '@/api/credit/baseData'
import { ApiError } from '@/api/credit/http'

const loading = ref(false)
const rows = ref([])
const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({ name: '' })

const rules = {
  name: [
    { required: true, message: '请输入学院名称', trigger: 'blur' },
    { max: 100, message: '不超过 100 字', trigger: 'blur' },
  ],
}

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load() {
  loading.value = true
  try {
    rows.value = await baseData.listColleges()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  modalOpen.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  modalOpen.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { name: form.name.trim() }
    if (editingId.value == null) {
      await baseData.createCollege(payload)
    } else {
      await baseData.updateCollege(editingId.value, payload)
    }
    ElMessage.success('保存成功')
    modalOpen.value = false
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await baseData.deleteCollege(row.id)
    ElMessage.success('删除成功')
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
          <span>学院管理</span>
          <el-button type="primary" :icon="Plus" @click="openCreate">新增学院</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column prop="name" label="学院名称" />
        <el-table-column label="操作" width="140" align="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              title="删除后不可恢复，且需先移除其下班级与学生。确认删除？"
              confirm-button-text="删除"
              cancel-button-text="取消"
              @confirm="remove(row)"
            >
              <template #reference>
                <el-button link type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="modalOpen" :title="editingId == null ? '新增学院' : '编辑学院'" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="学院名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入学院名称" clearable />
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
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
