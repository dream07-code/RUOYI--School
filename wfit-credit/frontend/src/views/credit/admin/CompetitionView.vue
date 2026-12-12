<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { PlusOutlined, SearchOutlined } from '@ant-design/icons-vue'
import {
  Badge,
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  message,
  type FormInstance,
  type TableColumnsType,
  type TablePaginationConfig,
} from 'ant-design-vue'

import * as catalog from '@/api/catalog'
import { ApiError } from '@/api/http'
import ExcelImporter from '@/components/ExcelImporter.vue'
import type { CatalogStatus, Competition } from '@/types/api'

const loading = ref(false)
const rows = ref<Competition[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)

const filters = reactive<{ keyword: string; type?: string; level?: string; status?: CatalogStatus }>({
  keyword: '',
})
const projectTypes = ref<string[]>([])

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({
  name: '',
  type: undefined as string | undefined,
  level: undefined as string | undefined,
  org: '',
  isKey: false,
})

const columns: TableColumnsType = [
  { title: '竞赛名称', dataIndex: 'name' },
  { title: '类型', dataIndex: 'type', width: 130 },
  { title: '级别', dataIndex: 'level', width: 80 },
  { title: '主办单位', dataIndex: 'org', ellipsis: true },
  { title: '重点赛事', dataIndex: 'isKey', width: 96 },
  { title: '状态', dataIndex: 'status', width: 88 },
  { title: '操作', dataIndex: 'action', width: 140, fixed: 'right' },
]

const pagination = computed<TablePaginationConfig>(() => ({
  current: page.value,
  pageSize: size.value,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load(): Promise<void> {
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
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.value = 1
  void load()
}

function resetFilters(): void {
  filters.keyword = ''
  filters.type = undefined
  filters.level = undefined
  filters.status = undefined
  search()
}

function onTableChange(pag: TablePaginationConfig): void {
  page.value = pag.current ?? 1
  size.value = pag.pageSize ?? 20
  void load()
}

function openCreate(): void {
  editingId.value = null
  form.name = ''
  form.type = projectTypes.value[1]
  form.level = undefined
  form.org = ''
  form.isKey = false
  modalOpen.value = true
}

function openEdit(record: Competition): void {
  editingId.value = record.id
  form.name = record.name
  form.type = record.type
  form.level = record.level
  form.org = record.org ?? ''
  form.isKey = record.isKey
  modalOpen.value = true
}

async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  const payload = {
    name: form.name.trim(),
    type: form.type as string,
    level: form.level as string,
    org: form.org.trim() || null,
    isKey: form.isKey,
  }
  saving.value = true
  try {
    if (editingId.value === null) {
      await catalog.createCompetition(payload)
      message.success('新增成功')
    } else {
      await catalog.updateCompetition(editingId.value, payload)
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

async function disable(record: Competition): Promise<void> {
  try {
    await catalog.disableCompetition(record.id)
    message.success('已停用')
    await load()
  } catch (e) {
    message.error(errText(e))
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
    <Card>
      <template #title>竞赛目录</template>
      <template #extra>
        <Space wrap>
          <Select
            v-model:value="filters.type"
            :options="projectTypes.map((t) => ({ value: t, label: t }))"
            placeholder="类型"
            style="width: 150px"
            allow-clear
            @change="search"
          />
          <Select
            v-model:value="filters.level"
            :options="catalog.COMPETITION_LEVELS.map((l) => ({ value: l, label: l }))"
            placeholder="级别"
            style="width: 100px"
            allow-clear
            @change="search"
          />
          <Select
            v-model:value="filters.status"
            :options="catalog.STATUS_OPTIONS"
            placeholder="状态"
            style="width: 110px"
            allow-clear
            @change="search"
          />
          <Input
            v-model:value="filters.keyword"
            placeholder="竞赛名称 / 主办单位"
            style="width: 200px"
            allow-clear
            @press-enter="search"
          >
            <template #prefix><SearchOutlined /></template>
          </Input>
          <Button @click="search">查询</Button>
          <Button @click="resetFilters">重置</Button>
          <ExcelImporter
            :action="catalog.importCompetitions"
            hint="模板列：序号、竞赛名称、主办单位、级别（可选列：竞赛类型）"
            @done="load"
          />
          <Button type="primary" @click="openCreate">
            <template #icon><PlusOutlined /></template>
            新增竞赛
          </Button>
        </Space>
      </template>

      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        :scroll="{ x: 1000 }"
        row-key="id"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'level'">
            <Tag color="blue">{{ record.level }}</Tag>
          </template>
          <template v-else-if="column.dataIndex === 'isKey'">
            <Tag v-if="record.isKey" color="gold">重点</Tag>
            <span v-else>—</span>
          </template>
          <template v-else-if="column.dataIndex === 'status'">
            <Badge
              :status="record.status === 'ACTIVE' ? 'success' : 'default'"
              :text="record.status === 'ACTIVE' ? '启用' : '停用'"
            />
          </template>
          <template v-else-if="column.dataIndex === 'action'">
            <Space>
              <Button type="link" size="small" @click="openEdit(record as Competition)">
                编辑
              </Button>
              <Popconfirm
                v-if="record.status === 'ACTIVE'"
                title="停用后该竞赛不再出现在申报下拉中，且不可用于新申报。确认停用？"
                ok-text="停用"
                cancel-text="取消"
                @confirm="disable(record as Competition)"
              >
                <Button type="link" size="small" danger>停用</Button>
              </Popconfirm>
            </Space>
          </template>
        </template>
      </Table>
    </Card>

    <Modal
      v-model:open="modalOpen"
      :title="editingId === null ? '新增竞赛' : '编辑竞赛'"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submit"
    >
      <Form ref="formRef" :model="form" layout="vertical">
        <FormItem
          label="竞赛名称"
          name="name"
          :rules="[{ required: true, message: '请输入竞赛名称' }, { max: 500, message: '不超过 500 字' }]"
        >
          <Input v-model:value="form.name" placeholder="与附件4 保持一致" allow-clear />
        </FormItem>
        <FormItem
          label="竞赛类型"
          name="type"
          :rules="[{ required: true, message: '请选择竞赛类型' }]"
        >
          <Select
            v-model:value="form.type"
            :options="projectTypes.map((t) => ({ value: t, label: t }))"
            placeholder="选择竞赛类型"
          />
        </FormItem>
        <FormItem label="竞赛级别" name="level" :rules="[{ required: true, message: '请选择级别' }]">
          <Select
            v-model:value="form.level"
            :options="catalog.COMPETITION_LEVELS.map((l) => ({ value: l, label: l }))"
            placeholder="附件4 原样 A1~B2"
          />
        </FormItem>
        <FormItem label="主办单位" name="org" :rules="[{ max: 200, message: '不超过 200 字' }]">
          <Input v-model:value="form.org" placeholder="选填" allow-clear />
        </FormItem>
        <FormItem label="重点赛事" name="isKey" extra="全国普通高校大学生竞赛排行榜 / 山东绩效考核表内赛事">
          <Switch v-model:checked="form.isKey" />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>
