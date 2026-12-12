<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { PlusOutlined, SearchOutlined } from '@ant-design/icons-vue'
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Space,
  Table,
  message,
  type FormInstance,
  type TableColumnsType,
  type TablePaginationConfig,
} from 'ant-design-vue'

import * as baseData from '@/api/baseData'
import { ApiError } from '@/api/http'
import ExcelImporter from '@/components/ExcelImporter.vue'
import type { Teacher } from '@/types/api'

const loading = ref(false)
const rows = ref<Teacher[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const keyword = ref('')

const modalOpen = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ teacherNo: '', name: '' })

const columns: TableColumnsType = [
  { title: '工号', dataIndex: 'teacherNo' },
  { title: '姓名', dataIndex: 'name' },
  { title: '负责班级数', dataIndex: 'classCount', width: 140 },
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
    const result = await baseData.pageTeachers({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined,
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

function onTableChange(pag: TablePaginationConfig): void {
  page.value = pag.current ?? 1
  size.value = pag.pageSize ?? 20
  void load()
}

function openCreate(): void {
  form.teacherNo = ''
  form.name = ''
  modalOpen.value = true
}

async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    await baseData.createTeacher({ teacherNo: form.teacherNo.trim(), name: form.name.trim() })
    message.success('新增成功')
    modalOpen.value = false
    page.value = 1
    await load()
  } catch (e) {
    message.error(errText(e))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container">
    <Card>
      <template #title>教师管理</template>
      <template #extra>
        <Space wrap>
          <Input
            v-model:value="keyword"
            placeholder="工号 / 姓名"
            style="width: 200px"
            allow-clear
            @press-enter="search"
          >
            <template #prefix><SearchOutlined /></template>
          </Input>
          <Button @click="search">查询</Button>
          <ExcelImporter
            :action="baseData.importTeachers"
            hint="模板列：工号、姓名"
            @done="load"
          />
          <Button type="primary" @click="openCreate">
            <template #icon><PlusOutlined /></template>
            新增教师
          </Button>
        </Space>
      </template>

      <Table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="pagination"
        row-key="id"
        @change="onTableChange"
      />
    </Card>

    <Modal
      v-model:open="modalOpen"
      title="新增教师"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submit"
    >
      <Form ref="formRef" :model="form" layout="vertical">
        <FormItem
          label="工号"
          name="teacherNo"
          :rules="[{ required: true, message: '请输入工号' }, { max: 32, message: '不超过 32 字' }]"
        >
          <Input v-model:value="form.teacherNo" placeholder="工号同时作为登录账号" allow-clear />
        </FormItem>
        <FormItem
          label="姓名"
          name="name"
          :rules="[{ required: true, message: '请输入姓名' }, { max: 50, message: '不超过 50 字' }]"
        >
          <Input v-model:value="form.name" placeholder="请输入姓名" allow-clear />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>
