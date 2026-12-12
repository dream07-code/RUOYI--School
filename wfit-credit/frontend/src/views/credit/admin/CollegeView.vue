<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Popconfirm,
  Space,
  Table,
  message,
  type FormInstance,
  type TableColumnsType,
} from 'ant-design-vue'

import * as baseData from '@/api/baseData'
import { ApiError } from '@/api/http'
import type { College } from '@/types/api'

const loading = ref(false)
const rows = ref<College[]>([])
const modalOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({ name: '' })

const columns: TableColumnsType = [
  { title: '学院名称', dataIndex: 'name' },
  { title: '操作', key: 'action', width: 140, align: 'right' },
]

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function load(): Promise<void> {
  loading.value = true
  try {
    rows.value = await baseData.listColleges()
  } catch (e) {
    message.error(errText(e))
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editingId.value = null
  form.name = ''
  modalOpen.value = true
}

function openEdit(row: College): void {
  editingId.value = row.id
  form.name = row.name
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
    const payload = { name: form.name.trim() }
    if (editingId.value == null) {
      await baseData.createCollege(payload)
    } else {
      await baseData.updateCollege(editingId.value, payload)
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

async function remove(row: College): Promise<void> {
  try {
    await baseData.deleteCollege(row.id)
    message.success('删除成功')
    await load()
  } catch (e) {
    message.error(errText(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container">
    <Card>
      <template #title>学院管理</template>
      <template #extra>
        <Button type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          新增学院
        </Button>
      </template>

      <Table :columns="columns" :data-source="rows" :loading="loading" :pagination="false" row-key="id">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'action'">
            <Space>
              <a @click="openEdit(record as College)">编辑</a>
              <Popconfirm
                title="删除后不可恢复，且需先移除其下班级与学生。确认删除？"
                ok-text="删除"
                cancel-text="取消"
                @confirm="remove(record as College)"
              >
                <a class="college__danger">删除</a>
              </Popconfirm>
            </Space>
          </template>
        </template>
      </Table>
    </Card>

    <Modal
      v-model:open="modalOpen"
      :title="editingId == null ? '新增学院' : '编辑学院'"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submit"
    >
      <Form ref="formRef" :model="form" layout="vertical">
        <FormItem
          label="学院名称"
          name="name"
          :rules="[{ required: true, message: '请输入学院名称' }, { max: 100, message: '不超过 100 字' }]"
        >
          <Input v-model:value="form.name" placeholder="请输入学院名称" allow-clear />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>

<style scoped>
.college__danger {
  color: #ff4d4f;
}
</style>
