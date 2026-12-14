<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as baseData from '@/api/credit/baseData'
import { ApiError } from '@/api/credit/http'

const TEACHER_PAGE_SIZE = 200

const loading = ref(false)
const rows = ref([])
const colleges = ref([])
const teachers = ref([])
const collegeFilter = ref(undefined)

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({
  collegeId: undefined,
  name: '',
  grade: '',
  teacherId: undefined,
})

const rules = {
  collegeId: [{ required: true, message: '请选择所属学院', trigger: 'change' }],
  name: [
    { required: true, message: '请输入班级名称', trigger: 'blur' },
    { max: 100, message: '不超过 100 字', trigger: 'blur' },
  ],
  grade: [
    { required: true, message: '请输入年级', trigger: 'blur' },
    { max: 20, message: '不超过 20 字', trigger: 'blur' },
  ],
}

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load() {
  loading.value = true
  try {
    rows.value = await baseData.listClasses({ collegeId: collegeFilter.value })
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    const [collegeList, teacherPage] = await Promise.all([
      baseData.listColleges(),
      baseData.pageTeachers({ page: 1, size: TEACHER_PAGE_SIZE }),
    ])
    colleges.value = collegeList
    teachers.value = teacherPage.list
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

function openCreate() {
  editingId.value = null
  form.collegeId = collegeFilter.value
  form.name = ''
  form.grade = ''
  form.teacherId = undefined
  modalOpen.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.collegeId = row.collegeId
  form.name = row.name
  form.grade = row.grade
  form.teacherId = row.teacherId ?? undefined
  modalOpen.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      collegeId: form.collegeId,
      name: form.name.trim(),
      grade: form.grade.trim(),
      teacherId: form.teacherId ?? null,
    }
    if (editingId.value == null) {
      await baseData.createClass(payload)
    } else {
      await baseData.updateClass(editingId.value, payload)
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
    await baseData.deleteClass(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

onMounted(async () => {
  await Promise.all([loadOptions(), load()])
})
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>班级管理</span>
          <div class="toolbar-group">
            <el-select
              v-model="collegeFilter"
              placeholder="按学院筛选"
              style="width: 200px"
              clearable
              @change="load"
            >
              <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-button :icon="Refresh" @click="load">刷新</el-button>
            <el-button type="primary" :icon="Plus" @click="openCreate">新增班级</el-button>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column prop="collegeName" label="学院" />
        <el-table-column prop="name" label="班级" />
        <el-table-column prop="grade" label="年级" width="120" />
        <el-table-column label="班主任" width="140">
          <template #default="{ row }">{{ row.teacherName ?? '未指定' }}</template>
        </el-table-column>
        <el-table-column label="学生数" width="100">
          <template #default="{ row }">{{ row.studentCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              title="删除后不可恢复，且需先移除该班学生。确认删除？"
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

    <el-dialog v-model="modalOpen" :title="editingId == null ? '新增班级' : '编辑班级'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="所属学院" prop="collegeId">
          <el-select v-model="form.collegeId" placeholder="请选择所属学院" style="width: 100%">
            <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级名称" prop="name">
          <el-input v-model="form.name" placeholder="如：计算机科学与技术 2023 级 1 班" clearable />
        </el-form-item>
        <el-form-item label="年级" prop="grade">
          <el-input v-model="form.grade" placeholder="如：2023" clearable />
        </el-form-item>
        <el-form-item label="班主任" prop="teacherId">
          <el-select v-model="form.teacherId" placeholder="可暂不指定" clearable filterable style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="`${t.name}（${t.teacherNo}）`" :value="t.id" />
          </el-select>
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
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
</style>
