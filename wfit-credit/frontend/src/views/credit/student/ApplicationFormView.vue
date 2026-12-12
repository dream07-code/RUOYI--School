<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Alert,
  Button,
  Card,
  DatePicker,
  Form,
  FormItem,
  Input,
  Select,
  Skeleton,
  Space,
  UploadDragger,
  message,
  type SelectProps,
  type UploadProps,
} from 'ant-design-vue'
import {
  ArrowLeftOutlined,
  DeleteOutlined,
  FilePdfOutlined,
  InboxOutlined,
} from '@ant-design/icons-vue'
import dayjs, { type Dayjs } from 'dayjs'

import * as applicationApi from '@/api/application'
import { ACCEPT_ATTR, ALLOWED_EXTENSIONS, MAX_UPLOAD_SIZE, extensionOf } from '@/api/application'
import * as catalog from '@/api/catalog'
import { ApiError } from '@/api/http'
import { uploadAttachment } from '@/api/upload'
import type { ApplicationCategory, ApplicationScoringOptions, Semester } from '@/types/api'
import { formatCredit } from '@/utils/application'

const MAX_ATTACHMENTS = 5
const LEADER_POSITION = '负责人'
const MEMBER_POSITION = '团队成员'

const categoryOptions = [
  { value: 'TRAINING', label: '大学生创新创业训练计划' },
  { value: 'COMPETITION', label: '创新创业竞赛' },
]
const positionOptions = [
  { value: LEADER_POSITION, label: '负责人' },
  { value: MEMBER_POSITION, label: '团队成员' },
]

interface Attachment {
  url: string
  name: string
}

/** 按名称搜索启用中的赛事。 */
const filterCompetition: NonNullable<SelectProps['filterOption']> = (input, option) =>
  String(option?.label ?? '')
    .toLowerCase()
    .includes(input.toLowerCase())

/** 接入表单的附件上传逻辑。 */
const customUpload: NonNullable<UploadProps['customRequest']> = (options) => {
  void doUpload(options)
}

const route = useRoute()
const router = useRouter()

const applicationId = computed(() => {
  const raw = route.params.id
  return typeof raw === 'string' && raw ? Number(raw) : null
})
const isEdit = computed(() => applicationId.value !== null)

const loading = ref(false)
const saving = ref(false)

const semester = ref<Semester | null>(null)
const scoringOptions = ref<ApplicationScoringOptions | null>(null)

const files = ref<Attachment[]>([])
const pendingUploads = ref(0)

const form = reactive<{
  projectCategory: ApplicationCategory | undefined
  competitionName: string | undefined
  competitionEdition: string
  competitionLevel: string | undefined
  awardLevel: string | undefined
  position: string | undefined
  awardTime: Dayjs | undefined
  certificateNo: string
}>({
  projectCategory: undefined,
  competitionName: undefined,
  competitionEdition: '',
  competitionLevel: undefined,
  awardLevel: undefined,
  position: undefined,
  awardTime: undefined,
  certificateNo: '',
})

const writable = computed(() => semester.value?.writable ?? false)
const isTraining = computed(() => form.projectCategory === 'TRAINING')
const competitionOptions = computed(() =>
  scoringOptions.value?.competitions.map(({ name }) => ({ label: name, value: name })) ?? [],
)
const selectedGroup = computed(() => {
  if (isTraining.value) {
    return 'TRAINING'
  }
  return scoringOptions.value?.competitions.find(({ name }) => name === form.competitionName)?.group
})
const groupRules = computed(() => scoringOptions.value?.rules.filter((rule) => rule.group === selectedGroup.value) ?? [])
const levelOptions = computed(() =>
  [...new Set(groupRules.value.map(({ level }) => level))].map((level) => ({ label: level, value: level })),
)
const levelRules = computed(() => groupRules.value.filter((rule) => rule.level === form.competitionLevel))
const awardOptions = computed(() =>
  levelRules.value.map(({ awardLevel }) => ({ label: awardLevel, value: awardLevel })),
)
const selectedRule = computed(() => levelRules.value.find((rule) => rule.awardLevel === form.awardLevel))
const previewCredit = computed(() =>
  selectedRule.value && form.position
    ? selectedRule.value.baseCredit * (form.position === LEADER_POSITION ? 1 : 0.5)
    : null,
)

function disabledDate(current: Dayjs): boolean {
  const s = semester.value
  if (!s) {
    return false
  }
  return current.isBefore(dayjs(s.awardStartDate), 'day') || current.isAfter(dayjs(s.awardEndDate), 'day')
}

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function loadOptions(): Promise<void> {
  const [scoring, current] = await Promise.all([
    catalog.applicationScoringOptions(),
    catalog.currentSemester(),
  ])
  scoringOptions.value = scoring
  semester.value = current
}

function onCategoryChange(): void {
  form.competitionName = undefined
  onCompetitionChange()
}

function onCompetitionChange(): void {
  form.competitionEdition = ''
  form.competitionLevel = undefined
  form.awardLevel = undefined
}

function onBeforeUpload(file: File): boolean {
  if (files.value.length + pendingUploads.value >= MAX_ATTACHMENTS) {
    message.warning(`最多上传 ${MAX_ATTACHMENTS} 份证明材料`)
    return false
  }
  const ext = extensionOf(file.name)
  if (!(ALLOWED_EXTENSIONS as readonly string[]).includes(ext)) {
    message.error('附件仅支持 JPG / PNG / PDF 格式')
    return false
  }
  if (file.size > MAX_UPLOAD_SIZE) {
    message.error(`附件不能超过 ${MAX_UPLOAD_SIZE / 1024 / 1024}MB`)
    return false
  }
  if (file.size === 0) {
    message.error('附件内容为空')
    return false
  }
  pendingUploads.value++
  return true
}

type UploadRequest = Parameters<NonNullable<UploadProps['customRequest']>>[0]

async function doUpload(options: UploadRequest): Promise<void> {
  const file = options.file
  try {
    if (!(file instanceof File)) {
      options.onError?.(new Error('不支持的文件类型'))
      return
    }
    const url = await uploadAttachment(file)
    files.value = [...files.value, { url, name: file.name }]
    message.success(`${file.name} 上传成功`)
    options.onSuccess?.({ url })
  } catch (e) {
    message.error(errText(e))
    options.onError?.(e as Error)
  } finally {
    pendingUploads.value--
  }
}

function removeFile(url: string): void {
  files.value = files.value.filter((f) => f.url !== url)
}

function isImage(url: string): boolean {
  return /\.(jpg|jpeg|png)$/i.test(url)
}

function goBack(): void {
  router.push({ name: 'my-applications' })
}

async function loadForEdit(id: number): Promise<void> {
  const detail = await applicationApi.getApplication(id)
  const app = detail.application
  if (!app.editable) {
    message.warning('该申报当前不可修改')
    await router.replace({ name: 'my-applications' })
    return
  }
  form.projectCategory = app.projectCategory
  if (app.projectCategory === 'TRAINING' || competitionOptions.value.some(({ value }) => value === app.competitionName)) {
    form.competitionName = app.competitionName
  }
  form.competitionEdition = app.competitionEdition ?? (form.competitionName && !isTraining.value ? dayjs(app.awardTime).format('YYYY') : '')
  if (levelOptions.value.some(({ value }) => value === app.competitionLevel)) {
    form.competitionLevel = app.competitionLevel
  }
  if (awardOptions.value.some(({ value }) => value === app.awardLevel)) {
    form.awardLevel = app.awardLevel
  }
  form.position = app.position === LEADER_POSITION ? LEADER_POSITION : MEMBER_POSITION
  form.awardTime = dayjs(app.awardTime)
  form.certificateNo = app.certificateNo ?? ''
  files.value = detail.attachmentUrls.map((url) => ({ url, name: url.split('/').pop() ?? url }))
}

async function submit(): Promise<void> {
  if (pendingUploads.value) return
  const name = form.competitionName?.trim()
  if (!form.projectCategory || !name || !selectedRule.value || !form.position) {
    message.error('请完整填写申报信息')
    return
  }
  const seasonYear = form.competitionEdition.trim()
  if (!isTraining.value && !/^[1-9]\d{3}$/.test(seasonYear)) {
    message.error('赛季年度须填写四位年份')
    return
  }
  if (!form.awardTime) {
    message.error(isTraining.value ? '请选择结项时间' : '请选择获奖时间')
    return
  }
  if (disabledDate(form.awardTime)) {
    message.error('获奖或结项时间须在上一学年内')
    return
  }
  if (files.value.length === 0) {
    message.error('请至少上传一份证明材料')
    return
  }

  const payload = {
    semesterId: isEdit.value ? undefined : semester.value?.id,
    projectCategory: form.projectCategory,
    competitionName: name,
    competitionEdition: isTraining.value ? undefined : seasonYear,
    competitionLevel: selectedRule.value.level,
    awardLevel: selectedRule.value.awardLevel,
    position: form.position,
    awardTime: form.awardTime.format('YYYY-MM-DD'),
    certificateNo: form.certificateNo.trim() || null,
    attachmentUrls: files.value.map((f) => f.url),
  }

  saving.value = true
  try {
    if (applicationId.value === null) {
      await applicationApi.createApplication(payload)
      message.success('申报已提交')
    } else {
      const updated = await applicationApi.updateApplication(applicationId.value, payload)
      message.success(updated.state === 'SUBMITTED' ? '修改已保存，正在重新进行 AI 审核' : '申报已更新')
    }
    await router.push({ name: 'my-applications' })
  } catch (e) {
    message.error(errText(e))
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await loadOptions()
    if (applicationId.value !== null) {
      await loadForEdit(applicationId.value)
    }
  } catch (e) {
    message.error(errText(e))
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page-container">
    <Card class="form-card" :bordered="false">
      <template #title>
        <Space>
          <Button type="text" @click="goBack">
            <template #icon><ArrowLeftOutlined /></template>
          </Button>
          <span>{{ isEdit ? '修改申报' : '新建申报' }}</span>
        </Space>
      </template>

      <Skeleton v-if="loading" active :paragraph="{ rows: 8 }" />

      <template v-else>
        <Alert
          v-if="semester"
          class="tip"
          :type="writable ? 'info' : 'warning'"
          show-icon
          :message="
            writable
              ? `上一学年获奖或结项时间 ${semester.awardStartDate} ~ ${semester.awardEndDate}`
              : `学期「${semester.name}」当前不可申报，提交将会被拒绝`
          "
          :description="writable ? `申报开放时间 ${semester.startDate} ~ ${semester.endDate}` : undefined"
        />
        <Alert
          v-else
          class="tip"
          type="warning"
          show-icon
          message="当前没有进行中的申报周期，请联系学生处配置"
        />

        <Form layout="vertical" class="form" :disabled="!writable">
          <div class="form__grid">
            <FormItem label="项目类型" required class="form__full">
              <Select
                v-model:value="form.projectCategory"
                :options="categoryOptions"
                placeholder="选择申报项目类型"
                @change="onCategoryChange"
              />
            </FormItem>

            <FormItem v-if="isTraining" label="训练计划项目名称" required class="form__full">
              <Input v-model:value="form.competitionName" :maxlength="200" placeholder="按结项材料填写项目全称" />
            </FormItem>

            <FormItem v-if="form.projectCategory === 'COMPETITION'" label="竞赛名称" required class="form__full">
              <Select
                v-model:value="form.competitionName"
                :options="competitionOptions"
                show-search
                :filter-option="filterCompetition"
                placeholder="搜索或选择竞赛名称"
                @change="onCompetitionChange"
              />
            </FormItem>

            <FormItem
              v-if="form.projectCategory === 'COMPETITION'"
              label="赛季年度"
              required
              class="form__full"
            >
              <Input v-model:value="form.competitionEdition" inputmode="numeric" :maxlength="4" placeholder="如 2025、2026" />
            </FormItem>

            <FormItem :label="isTraining ? '项目级别' : '比赛级别'" required>
              <Select
                v-model:value="form.competitionLevel"
                :options="levelOptions"
                :disabled="levelOptions.length === 0"
                placeholder="选择级别"
                @change="form.awardLevel = undefined"
              />
            </FormItem>

            <FormItem :label="isTraining ? '结项结果' : '获奖等级'" required>
              <Select
                v-model:value="form.awardLevel"
                :options="awardOptions"
                :disabled="awardOptions.length === 0"
                :placeholder="isTraining ? '选择结项结果' : '选择获奖等级'"
              />
            </FormItem>

            <FormItem
              label="本人角色"
              :extra="form.projectCategory === 'COMPETITION' ? '单人比赛请选择「负责人」。' : undefined"
              required
            >
              <Select
                v-model:value="form.position"
                :options="positionOptions"
                placeholder="选择负责人或团队成员"
              />
            </FormItem>

            <FormItem :label="isTraining ? '结项时间' : '获奖时间'" required>
              <DatePicker
                v-model:value="form.awardTime"
                class="form__date"
                format="YYYY-MM-DD"
                :default-picker-value="semester ? dayjs(semester.awardEndDate) : undefined"
                :disabled-date="disabledDate"
                :placeholder="isTraining ? '选择结项日期' : '选择获奖日期'"
              />
            </FormItem>

            <FormItem :label="isTraining ? '项目编号' : '证书编号'">
              <Input
                v-model:value="form.certificateNo"
                :maxlength="100"
                placeholder="选填"
              />
            </FormItem>

            <Alert
              v-if="previewCredit !== null"
              class="tip form__full"
              type="info"
              show-icon
              :message="`单项预计学分 ${formatCredit(previewCredit)}`"
              :description="
                isTraining
                  ? '负责人按满分，团队成员减半，成员每年最多计分一次。'
                  : '负责人按满分，团队成员减半。同一赛事同一赛季按最高获奖级别计分，成员累计最多计分三次。'
              "
            />

            <FormItem :label="`证明材料（${files.length}/${MAX_ATTACHMENTS}）`" required class="form__full">
              <UploadDragger
                :accept="ACCEPT_ATTR"
                :show-upload-list="false"
                :before-upload="onBeforeUpload"
                :custom-request="customUpload"
                :disabled="saving || files.length + pendingUploads >= MAX_ATTACHMENTS"
                multiple
              >
                <InboxOutlined class="uploader__icon" />
                <p class="uploader__title">
                  {{ files.length >= MAX_ATTACHMENTS ? '已达到上传上限' : '点击或拖拽证书到此处上传' }}
                </p>
                <p class="uploader__hint">支持 JPG / PNG / PDF，单份不超过 20MB</p>
              </UploadDragger>
              <p v-if="pendingUploads" class="uploader__hint uploader__status" role="status">
                正在上传 {{ pendingUploads }} 份材料…
              </p>

              <div v-if="files.length" class="uploader__files">
                <div v-for="file in files" :key="file.url" class="file">
                  <img v-if="isImage(file.url)" :src="file.url" class="file__thumb" alt="" />
                  <div v-else class="file__thumb file__thumb--pdf">
                    <FilePdfOutlined />
                  </div>
                  <div class="file__meta">
                    <span class="file__name" :title="file.name">{{ file.name }}</span>
                    <a :href="file.url" target="_blank" rel="noopener" class="file__link">
                      查看
                    </a>
                  </div>
                  <Button type="text" danger size="small" @click="removeFile(file.url)">
                    <template #icon><DeleteOutlined /></template>
                  </Button>
                </div>
              </div>
            </FormItem>
          </div>

          <div class="form__actions">
            <Button @click="goBack">取消</Button>
            <Button type="primary" :loading="saving" :disabled="!writable || pendingUploads > 0" @click="submit">
              {{ isEdit ? '保存修改' : '提交申报' }}
            </Button>
          </div>
        </Form>
      </template>
    </Card>
  </div>
</template>

<style scoped>
.form-card {
  max-width: 900px;
  margin: 0 auto;
  border-radius: 12px;
  box-shadow: 0 1px 6px rgb(0 0 0 / 6%);
}

.tip {
  margin-bottom: 20px;
  border-radius: 8px;
}

.form__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.form__full {
  grid-column: 1 / -1;
}

.form__date {
  width: 100%;
}

.uploader__icon {
  font-size: 28px;
  color: #1677ff;
}

.uploader__title {
  margin: 6px 0 2px;
}

.uploader__hint {
  margin: 0;
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.uploader__status {
  margin-top: 8px;
}

.uploader__files {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.file {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
}

.file__thumb {
  width: 40px;
  height: 40px;
  object-fit: cover;
  border-radius: 6px;
  background: #fff;
}

.file__thumb--pdf {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #cf1322;
}

.file__meta {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.file__name {
  font-size: 13px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.file__link {
  font-size: 12px;
}

.form__actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 8px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

@media (max-width: 768px) {
  /* 必须是 minmax(0,1fr)：纯 1fr 的下限是内容的 min-content，长竞赛名会把单列撑破 */
  .form__grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .form__actions {
    flex-direction: column-reverse;
  }

  .form__actions :deep(.ant-btn) {
    width: 100%;
  }
}
</style>
