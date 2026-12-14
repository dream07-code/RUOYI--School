<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as catalog from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import ExcelImporter from '@/components/credit/ExcelImporter.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)

const filters = reactive({
  keyword: '',
  type: undefined,
  level: undefined,
  status: undefined,
})
const projectTypes = ref([])

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({
  name: '',
  type: undefined,
  level: undefined,
  org: '',
  isKey: false,
})

const rules = {
  name: [
    { required: true, message: '请输入竞赛名称', trigger: 'blur' },
    { max: 500, message: '不超过 500 字', trigger: 'blur' },
  ],
  type: [{ required: true, message: '请选择竞赛类型', trigger: 'change' }],
  level: [{ required: true, message: '请选择级别', trigger: 'change' }],
  org: [{ max: 200, message: '不超过 200 字', trigger: 'blur' }],
}

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load() {
  loading.value = true
  try {
    const result = await catalog.pageCompetitions({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      type: filters.type,
      level: filters.level,
      status: filters.status,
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

function resetFilters() {
  filters.keyword = ''
  filters.type = undefined
  filters.level = undefined
  filters.status = undefined
  search()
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
  editingId.value = null
  form.name = ''
  form.type = projectTypes.value[1]
  form.level = undefined
  form.org = ''
  form.isKey = false
  modalOpen.value = true
}

function openEdit(record) {
  editingId.value = record.id
  form.name = record.name
  form.type = record.type
  form.level = record.level
  form.org = record.org ?? ''
  form.isKey = record.isKey
  modalOpen.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  const payload = {
    name: form.name.trim(),
    type: form.type,
    level: form.level,
    org: form.org.trim() || null,
    isKey: form.isKey,
  }
  saving.value = true
  try {
    if (editingId.value === null) {
      await catalog.createCompetition(payload)
      ElMessage.success('新增成功')
    } else {
      await catalog.updateCompetition(editingId.value, payload)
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

async function disable(record) {
  try {
    await catalog.disableCompetition(record.id)
    ElMessage.success('已停用')
    await load()
  } catch (e) {
    ElMessage.error(errText(e))
  }
}

onMounted(async () => {
  try {
    projectTypes.value = (await catalog.listProjectTypeOptions()).map((o) => o.value)
  } catch {
    projectTypes.value = []
  }
  await load()
})
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>竞赛目录</span>
          <div class="toolbar-group">
            <el-select v-model="filters.type" placeholder="类型" style="width: 150px" clearable @change="search">
              <el-option v-for="t in projectTypes" :key="t" :label="t" :value="t" />
            </el-select>
            <el-select v-model="filters.level" placeholder="级别" style="width: 100px" clearable @change="search">
              <el-option v-for="l in catalog.COMPETITION_LEVELS" :key="l" :label="l" :value="l" />
            </el-select>
            <el-select v-model="filters.status" placeholder="状态" style="width: 110px" clearable @change="search">
              <el-option v-for="o in catalog.STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
            <el-input
              v-model="filters.keyword"
              placeholder="竞赛名称 / 主办单位"
              style="width: 200px"
              clearable
              :prefix-icon="Search"
              @keyup.enter="search"
              @clear="search"
            />
            <el-button @click="search">查询</el-button>
            <el-button @click="resetFilters">重置</el-button>
            <ExcelImporter
              :action="catalog.importCompetitions"
              hint="模板列：序号、竞赛名称、主办单位、级别（可选列：竞赛类型）"
              @done="load"
            />
            <el-button type="primary" :icon="Plus" @click="openCreate">新增竞赛</el-button>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column prop="name" label="竞赛名称" min-width="220" />
        <el-table-column prop="type" label="类型" width="130" />
        <el-table-column label="级别" width="80">
          <template #default="{ row }"><el-tag type="primary" size="small">{{ row.level }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="org" label="主办单位" min-width="180" show-overflow-tooltip />
        <el-table-column label="重点赛事" width="96">
          <template #default="{ row }">
            <el-tag v-if="row.isKey" type="warning" size="small">重点</el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <span class="status-dot" :class="row.status === 'ACTIVE' ? 'is-active' : 'is-disabled'" />
            {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              v-if="row.status === 'ACTIVE'"
              title="停用后该竞赛不再出现在申报下拉中，且不可用于新申报。确认停用？"
              confirm-button-text="停用"
              cancel-button-text="取消"
              @confirm="disable(row)"
            >
              <template #reference>
                <el-button link type="danger" size="small">停用</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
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

    <el-dialog v-model="modalOpen" :title="editingId === null ? '新增竞赛' : '编辑竞赛'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="竞赛名称" prop="name">
          <el-input v-model="form.name" placeholder="与附件4 保持一致" clearable />
        </el-form-item>
        <el-form-item label="竞赛类型" prop="type">
          <el-select v-model="form.type" placeholder="选择竞赛类型" style="width: 100%">
            <el-option v-for="t in projectTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="竞赛级别" prop="level">
          <el-select v-model="form.level" placeholder="附件4 原样 A1~B2" style="width: 100%">
            <el-option v-for="l in catalog.COMPETITION_LEVELS" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="主办单位" prop="org">
          <el-input v-model="form.org" placeholder="选填" clearable />
        </el-form-item>
        <el-form-item label="重点赛事" prop="isKey">
          <el-switch v-model="form.isKey" />
          <div class="comp-extra">全国普通高校大学生竞赛排行榜 / 山东绩效考核表内赛事</div>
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
.comp-extra { width: 100%; font-size: 12px; color: rgba(0, 0, 0, 0.45); margin-top: 4px; }
.status-dot { display: inline-block; width: 6px; height: 6px; border-radius: 50%; margin-right: 6px; vertical-align: middle; }
.status-dot.is-active { background: #52c41a; }
.status-dot.is-disabled { background: #bfbfbf; }
</style>
