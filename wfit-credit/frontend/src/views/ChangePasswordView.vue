<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Alert, Button, Card, Form, FormItem, InputPassword, message } from 'ant-design-vue'

import type { Rule } from 'ant-design-vue/es/form'

import { changePassword } from '@/api/auth'
import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const loading = ref(false)
const errorText = ref('')

/** 种子账号首次登录必须改密，此时不允许跳过 */
const forced = computed(() => auth.mustChangePassword)

const rules: Record<string, Rule[]> = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 64, message: '密码长度须为 8~64 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule: Rule, value: string) =>
        value === form.newPassword ? Promise.resolve() : Promise.reject('两次输入的新密码不一致'),
      trigger: 'blur',
    },
  ],
}

async function onSubmit(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    await changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    await auth.loadMe()
    message.success('密码修改成功')
    if (forced.value) {
      await router.replace('/')
    } else {
      await router.back()
    }
  } catch (error) {
    errorText.value = error instanceof ApiError ? error.message : '修改失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="change-password">
    <Card class="change-password__card" :bordered="false">
      <h2 class="change-password__title">修改密码</h2>
      <p v-if="forced" class="change-password__hint">首次登录须修改初始密码后方可使用系统</p>

      <Alert v-if="errorText" type="error" :message="errorText" show-icon class="change-password__alert" />

      <Form :model="form" :rules="rules" layout="vertical" @finish="onSubmit">
        <FormItem name="oldPassword">
          <InputPassword v-model:value="form.oldPassword" size="large" placeholder="当前密码" />
        </FormItem>

        <FormItem name="newPassword">
          <InputPassword v-model:value="form.newPassword" size="large" placeholder="新密码（8~64 位）" />
        </FormItem>

        <FormItem name="confirmPassword">
          <InputPassword v-model:value="form.confirmPassword" size="large" placeholder="确认新密码" />
        </FormItem>

        <FormItem>
          <Button type="primary" html-type="submit" size="large" block :loading="loading">
            确认修改
          </Button>
        </FormItem>
      </Form>
    </Card>
  </div>
</template>

<style scoped>
.change-password {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px 16px;
}

.change-password__card {
  width: 100%;
  max-width: 420px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  border-radius: 12px;
}

.change-password__title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.change-password__hint {
  margin: 8px 0 0;
  font-size: 13px;
  color: rgba(0, 0, 0, 0.45);
}

.change-password__alert {
  margin: 16px 0;
}
</style>
