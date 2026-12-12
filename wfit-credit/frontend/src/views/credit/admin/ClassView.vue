<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  message,
  type FormInstance,
  type TableColumnsType,
} from 'ant-design-vue'

import * as baseData from '@/api/baseData'
import { ApiError } from '@/api/http'
import type { College, SchoolClass, Teacher } from '@/types/api'

/** 教师下拉一次取满（后端 size 上限 200），班级维护不属于高频分页场景 */
const TEACHER_PAGE_SIZE = 200

const loading = ref(false)
const rows = ref<SchoolClass[]>([])
const colleges = ref<College[]>([])
const teachers = ref<Teacher[]>([])
const collegeFilter = ref<number | undefined>(undefined)

const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<{
  collegeId: number | undefined
  name: string
  grade: string
  teacherId: number | undefined
}>({ collegeId: undefined, name: '', grade: '', teacherId: undefined })

const columns: TableColumnsType = [
  { title: '学院', dataIndex: 'collegeName' },
  { title: '班级', dataIndex: 'name' },
  { title: '年级', dataIndex: 'grade', width: 120 },
  { title: '班主任', dataIndex: 'teacherName', width: 140 },
  { title: '学生数', dataIndex: 'studentCount', width: 100 },
  { title: '操作', key: 'action', width: 140, align: 'right' },
]

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load(): Promise<void> {
  loading.value = true
  try {
    rows.value = await baseData.listClasses({ collegeId: collegeFilter.value })
  } catch (e) {
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

async function loadOptions(): Promise<void> {
  try {
    const [collegeList, teacherPage] = await Promise.all([
      baseData.listColleges(),
      baseData.pageTeachers({ page: 1, size: TEACHER_PAGE_SIZE }),
    ])
    colleges.value = collegeList
    teachers.value = teacherPage.list
  } catch (e) {
    message.error(errText(e))
  }
}

function openCreate(): void {
  editingId.value = null
  form.collegeId = collegeFilter.value
  form.name = ''
  form.grade = ''
  form.teacherId = undefined
  modalOpen.value = true
}

function openEdit(row: SchoolClass): void {
  editingId.value = row.id
  form.collegeId = row.collegeId
  form.name = row.name
  form.grade = row.grade
  form.teacherId = row.teacherId ?? undefined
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
    const payload = {
      collegeId: form.collegeId as number,
      name: form.name.trim(),
      grade: form.grade.trim(),
      teacherId: form.teacherId ?? null,
    }
    if (editingId.value == null) {
      await baseData.createClass(payload)
    } else {
      await baseData.updateClass(editingId.value, payload)
    }
    message.success('保存成功')
    modalOpen.value = false
    await load()
  } catch (e) {
    message.error(errText(e))
  } finally {
    saving.value = false
  }
}

async function remove(row: SchoolClass): Promise<void> {
  try {
    await baseData.deleteClass(row.id)
    message.success('删除成功')
    await load()
  } catch (e) {
    message.error(errText(e))
  }
}

onMounted(async () => {
  await Promise.all([loadOptions(), load()])
})
</script>

<template>
  <div class="page-container">
    <Card>
      <template #title>班级管理</template>
      <template #extra>
        <Space>
          <Select
            v-model:value="collegeFilter"
            :options="colleges.map((c) => ({ label: c.name, value: c.id }))"
            placeholder="按学院筛选"
            style="width: 200px"
            allow-clear
            @change="load"
          />
          <Button @click="load">
            <template #icon><ReloadOutlined /></template>
            刷新
          </Button>
          <Button type="primary" @click="openCreate">
            <template #icon><PlusOutlined /></template>
            新增班级
          </Button>
        </Space>
      </template>

      <Table :columns="columns" :data-source="rows" :loading="loading" :pagination="false" row-key="id">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'teacherName'">{{ record.teacherName ?? '未指定' }}</template>
          <template v-else-if="column.dataIndex === 'studentCount'">{{ record.studentCount ?? 0 }}</template>
          <template v-else-if="column.key === 'action'">
            <Space>
              <a @click="openEdit(record as SchoolClass)">编辑</a>
              <Popconfirm
                title="删除后不可恢复，且需先移除该班学生。确认删除？"
                ok-text="删除"
                cancel-text="取消"
                @confirm="remove(record as SchoolClass)"
              >
                <a class="class__danger">删除</a>
              </Popconfirm>
            </Space>
          </template>
        </template>
      </Table>
    </Card>

    <Modal
      v-model:open="modalOpen"
      :title="editingId == null ? '新增班级' : '编辑班级'"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submit"
    >
      <Form ref="formRef" :model="form" layout="vertical">
        <FormItem
          label="所属学院"
          name="collegeId"
          :rules="[{ required: true, message: '请选择所属学院' }]"
        >
          <Select
            v-model:value="form.collegeId"
            :options="colleges.map((c) => ({ label: c.name, value: c.id }))"
            placeholder="请选择所属学院"
          />
        </FormItem>
        <FormItem
          label="班级名称"
          name="name"
          :rules="[{ required: true, message: '请输入班级名称' }, { max: 100, message: '不超过 100 字' }]"
        >
          <Input v-model:value="form.name" placeholder="如：计算机科学与技术 2023 级 1 班" allow-clear />
        </FormItem>
        <FormItem
          label="年级"
          name="grade"
          :rules="[{ required: true, message: '请输入年级' }, { max: 20, message: '不超过 20 字' }]"
        >
          <Input v-model:value="form.grade" placeholder="如：2023" allow-clear />
        </FormItem>
        <FormItem label="班主任" name="teacherId">
          <Select
            v-model:value="form.teacherId"
            :options="teachers.map((t) => ({ label: `${t.name}（${t.teacherNo}）`, value: t.id }))"
            placeholder="可暂不指定"
            allow-clear
            show-search
            option-filter-prop="label"
          />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>

<style scoped>
.class__danger {
  color: #ff4d4f;
}
</style>
