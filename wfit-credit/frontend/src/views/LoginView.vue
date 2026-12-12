<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LockOutlined, UserOutlined } from '@ant-design/icons-vue'
import { Alert, Button, Card, Form, FormItem, Input, InputPassword } from 'ant-design-vue'

import type { Rule } from 'ant-design-vue/es/form'

import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const form = reactive({ account: '', password: '' })
const loading = ref(false)
const errorText = ref('')

const rules: Record<string, Rule[]> = {
  account: [{ required: true, message: '请输入学号或工号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function onSubmit(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    const user = await auth.login({ ...form })
    if (user.mustChangePassword) {
      await router.replace({ name: 'change-password' })
      return
    }
    const redirect = route.query.redirect
    if (typeof redirect === 'string') {
      await router.replace(redirect)
      return
    }
    // 学生的日常入口就是申报本身，直接落到「我的申报」而非首页
    await router.replace(user.role === 'STUDENT' ? { name: 'my-applications' } : '/')
  } catch (error) {
    errorText.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <Card class="login__card" :bordered="false">
      <div class="login__head">
        <h1 class="login__title">创新创业工程学分</h1>
        <h2 class="login__subtitle">申报审核系统</h2>
        <p class="login__hint">请使用学号 / 工号登录</p>
      </div>

      <Alert v-if="errorText" type="error" :message="errorText" show-icon class="login__alert" />

      <Form :model="form" :rules="rules" layout="vertical" @finish="onSubmit">
        <FormItem name="account">
          <Input v-model:value="form.account" size="large" placeholder="学号 / 工号" allow-clear>
            <template #prefix><UserOutlined /></template>
          </Input>
        </FormItem>

        <FormItem name="password">
          <InputPassword v-model:value="form.password" size="large" placeholder="密码">
            <template #prefix><LockOutlined /></template>
          </InputPassword>
        </FormItem>

        <FormItem>
          <Button type="primary" html-type="submit" size="large" block :loading="loading">
            登录
          </Button>
        </FormItem>
      </Form>
    </Card>
  </div>
</template>

<style scoped>
.login {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100%;
  padding: 24px 16px;
  background: linear-gradient(160deg, #e6f4ff 0%, #f0f2f5 55%, #f6ffed 100%);
}

.login__card {
  width: 100%;
  max-width: 400px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  border-radius: 12px;
}

.login__head {
  text-align: center;
  margin-bottom: 24px;
}

.login__title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
}

.login__subtitle {
  margin: 4px 0 0;
  font-size: 18px;
  font-weight: 500;
  color: var(--app-primary);
}

.login__hint {
  margin: 12px 0 0;
  font-size: 13px;
  color: rgba(0, 0, 0, 0.45);
}

.login__alert {
  margin-bottom: 16px;
}

@media (max-width: 576px) {
  .login__title {
    font-size: 19px;
  }

  .login__subtitle {
    font-size: 16px;
  }
}
</style>
