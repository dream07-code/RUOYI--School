<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as baseData from '@/api/credit/baseData'
import { ApiError } from '@/api/credit/http'
import ExcelImporter from '@/components/credit/ExcelImporter.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const keyword = ref('')

const modalOpen = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ teacherNo: '', name: '' })

const rules = {
  teacherNo: [
    { required: true, message: '请输入工号', trigger: 'blur' },
    { max: 32, message: '不超过 32 字', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { max: 50, message: '不超过 50 字', trigger: 'blur' },
  ],
}

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load() {
  loading.value = true
  try {
    const result = await baseData.pageTeachers({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined,
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  void load()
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

function openCreate() {
  form.teacherNo = ''
  form.name = ''
  modalOpen.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await baseData.createTeacher({ teacherNo: form.teacherNo.trim(), name: form.name.trim() })
    ElMessage.success('新增成功')
    modalOpen.value = false
    page.value = 1
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>教师管理</span>
          <div class="toolbar-group">
            <el-input
              v-model="keyword"
              placeholder="工号 / 姓名"
              style="width: 200px"
              clearable
              :prefix-icon="Search"
              @keyup.enter="search"
              @clear="search"
            />
            <el-button @click="search">查询</el-button>
            <ExcelImporter :action="baseData.importTeachers" hint="模板列：工号、姓名" @done="load" />
            <el-button type="primary" :icon="Plus" @click="openCreate">新增教师</el-button>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column prop="teacherNo" label="工号" />
        <el-table-column prop="name" label="姓名" />
        <el-table-column prop="classCount" label="负责班级数" width="140" />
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

    <el-dialog v-model="modalOpen" title="新增教师" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="工号" prop="teacherNo">
          <el-input v-model="form.teacherNo" placeholder="工号同时作为登录账号" clearable />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" clearable />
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
