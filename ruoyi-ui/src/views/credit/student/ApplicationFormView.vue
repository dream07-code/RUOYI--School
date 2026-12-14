<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Delete, Document, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

import * as applicationApi from '@/api/credit/application'
import { ACCEPT_ATTR, ALLOWED_EXTENSIONS, MAX_UPLOAD_SIZE, extensionOf } from '@/api/credit/application'
import * as catalog from '@/api/credit/catalog'
import { ApiError } from '@/api/credit/http'
import { uploadAttachment } from '@/api/credit/upload'
import { formatCredit } from '@/utils/credit/application'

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

const route = useRoute()
const router = useRouter()

const applicationId = computed(() => {
  const raw = route.params.id
  return typeof raw === 'string' && raw ? Number(raw) : null
})
const isEdit = computed(() => applicationId.value !== null)

const loading = ref(false)
const saving = ref(false)

const semester = ref(null)
const scoringOptions = ref(null)

const files = ref([])
const pendingUploads = ref(0)

const form = reactive({
  projectCategory: undefined,
  competitionName: undefined,
  competitionEdition: '',
  competitionLevel: undefined,
  awardLevel: undefined,
  position: undefined,
  awardTime: '',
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

function disabledDate(date) {
  const s = semester.value
  if (!s) return false
  const current = dayjs(date)
  return current.isBefore(dayjs(s.awardStartDate), 'day') || current.isAfter(dayjs(s.awardEndDate), 'day')
}

function errText(e) {
  return e instanceof ApiError ? e.message : '操作失败，请稍后重试'
}

async function loadOptions() {
  const [scoring, current] = await Promise.all([
    catalog.applicationScoringOptions(),
    catalog.currentSemester(),
  ])
  scoringOptions.value = scoring
  semester.value = current
}

function onCategoryChange() {
  form.competitionName = undefined
  onCompetitionChange()
}

function onCompetitionChange() {
  form.competitionEdition = ''
  form.competitionLevel = undefined
  form.awardLevel = undefined
}

function onBeforeUpload(file) {
  if (files.value.length + pendingUploads.value >= MAX_ATTACHMENTS) {
    ElMessage.warning(`最多上传 ${MAX_ATTACHMENTS} 份证明材料`)
    return false
  }
  const ext = extensionOf(file.name)
  if (!ALLOWED_EXTENSIONS.includes(ext)) {
    ElMessage.error('附件仅支持 JPG / PNG / PDF 格式')
    return false
  }
  if (file.size > MAX_UPLOAD_SIZE) {
    ElMessage.error(`附件不能超过 ${MAX_UPLOAD_SIZE / 1024 / 1024}MB`)
    return false
  }
  if (file.size === 0) {
    ElMessage.error('附件内容为空')
    return false
  }
  pendingUploads.value++
  return true
}

async function customUpload(options) {
  const file = options.file
  try {
    const url = await uploadAttachment(file)
    files.value = [...files.value, { url, name: file.name }]
    ElMessage.success(`${file.name} 上传成功`)
    options.onSuccess?.({ url })
  } catch (e) {
    ElMessage.error(errText(e))
    options.onError?.(e)
  } finally {
    pendingUploads.value--
  }
}

function removeFile(url) {
  files.value = files.value.filter((f) => f.url !== url)
}

function isImage(url) {
  return /\.(jpg|jpeg|png)$/i.test(url)
}

function goBack() {
  router.push({ name: 'my-applications' })
}

async function loadForEdit(id) {
  const detail = await applicationApi.getApplication(id)
  const app = detail.application
  if (!app.editable) {
    ElMessage.warning('该申报当前不可修改')
    await router.replace({ name: 'my-applications' })
    return
  }
  form.projectCategory = app.projectCategory
  if (app.projectCategory === 'TRAINING' || competitionOptions.value.some(({ value }) => value === app.competitionName)) {
    form.competitionName = app.competitionName
  }
  form.competitionEdition =
    app.competitionEdition ?? (form.competitionName && !isTraining.value ? dayjs(app.awardTime).format('YYYY') : '')
  if (levelOptions.value.some(({ value }) => value === app.competitionLevel)) {
    form.competitionLevel = app.competitionLevel
  }
  if (awardOptions.value.some(({ value }) => value === app.awardLevel)) {
    form.awardLevel = app.awardLevel
  }
  form.position = app.position === LEADER_POSITION ? LEADER_POSITION : MEMBER_POSITION
  form.awardTime = app.awardTime ?? ''
  form.certificateNo = app.certificateNo ?? ''
  files.value = detail.attachmentUrls.map((url) => ({ url, name: url.split('/').pop() ?? url }))
}

async function submit() {
  if (pendingUploads.value) return
  const name = form.competitionName?.trim()
  if (!form.projectCategory || !name || !selectedRule.value || !form.position) {
    ElMessage.error('请完整填写申报信息')
    return
  }
  const seasonYear = form.competitionEdition.trim()
  if (!isTraining.value && !/^[1-9]\d{3}$/.test(seasonYear)) {
    ElMessage.error('赛季年度须填写四位年份')
    return
  }
  if (!form.awardTime) {
    ElMessage.error(isTraining.value ? '请选择结项时间' : '请选择获奖时间')
    return
  }
  if (disabledDate(form.awardTime)) {
    ElMessage.error('获奖或结项时间须在上一学年内')
    return
  }
  if (files.value.length === 0) {
    ElMessage.error('请至少上传一份证明材料')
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
    awardTime: dayjs(form.awardTime).format('YYYY-MM-DD'),
    certificateNo: form.certificateNo.trim() || null,
    attachmentUrls: files.value.map((f) => f.url),
  }

  saving.value = true
  try {
    if (applicationId.value === null) {
      await applicationApi.createApplication(payload)
      ElMessage.success('申报已提交')
    } else {
      const updated = await applicationApi.updateApplication(applicationId.value, payload)
      ElMessage.success(updated.state === 'SUBMITTED' ? '修改已保存，正在重新进行 AI 审核' : '申报已更新')
    }
    await router.push({ name: 'my-applications' })
  } catch (e) {
    ElMessage.error(errText(e))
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
    ElMessage.error(errText(e))
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page-container">
    <el-card class="form-card" shadow="never">
      <template #header>
        <div class="form-card__head">
          <el-button text :icon="ArrowLeft" @click="goBack" />
          <span>{{ isEdit ? '修改申报' : '新建申报' }}</span>
        </div>
      </template>

      <el-skeleton v-if="loading" animated :rows="8" />

      <template v-else>
        <el-alert
          v-if="semester"
          class="tip"
          :type="writable ? 'info' : 'warning'"
          show-icon
          :closable="false"
          :title="
            writable
              ? `上一学年获奖或结项时间 ${semester.awardStartDate} ~ ${semester.awardEndDate}`
              : `学期「${semester.name}」当前不可申报，提交将会被拒绝`
          "
          :description="writable ? `申报开放时间 ${semester.startDate} ~ ${semester.endDate}` : undefined"
        />
        <el-alert
          v-else
          class="tip"
          type="warning"
          show-icon
          :closable="false"
          title="当前没有进行中的申报周期，请联系学生处配置"
        />

        <el-form label-position="top" class="form" :disabled="!writable">
          <div class="form__grid">
            <el-form-item label="项目类型" required class="form__full">
              <el-select
                v-model="form.projectCategory"
                placeholder="选择申报项目类型"
                class="form__control"
                @change="onCategoryChange"
              >
                <el-option v-for="opt in categoryOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </el-form-item>

            <el-form-item v-if="isTraining" label="训练计划项目名称" required class="form__full">
              <el-input v-model="form.competitionName" :maxlength="200" placeholder="按结项材料填写项目全称" />
            </el-form-item>

            <el-form-item v-if="form.projectCategory === 'COMPETITION'" label="竞赛名称" required class="form__full">
              <el-select
                v-model="form.competitionName"
                filterable
                placeholder="搜索或选择竞赛名称"
                class="form__control"
                @change="onCompetitionChange"
              >
                <el-option
                  v-for="opt in competitionOptions"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </el-select>
            </el-form-item>

            <el-form-item
              v-if="form.projectCategory === 'COMPETITION'"
              label="赛季年度"
              required
              class="form__full"
            >
              <el-input v-model="form.competitionEdition" inputmode="numeric" :maxlength="4" placeholder="如 2025、2026" />
            </el-form-item>

            <el-form-item :label="isTraining ? '项目级别' : '比赛级别'" required>
              <el-select
                v-model="form.competitionLevel"
                :disabled="levelOptions.length === 0"
                placeholder="选择级别"
                class="form__control"
                @change="form.awardLevel = undefined"
              >
                <el-option v-for="opt in levelOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </el-form-item>

            <el-form-item :label="isTraining ? '结项结果' : '获奖等级'" required>
              <el-select
                v-model="form.awardLevel"
                :disabled="awardOptions.length === 0"
                :placeholder="isTraining ? '选择结项结果' : '选择获奖等级'"
                class="form__control"
              >
                <el-option v-for="opt in awardOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </el-form-item>

            <el-form-item label="本人角色" required>
              <el-select
                v-model="form.position"
                placeholder="选择负责人或团队成员"
                class="form__control"
              >
                <el-option v-for="opt in positionOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
              <div v-if="form.projectCategory === 'COMPETITION'" class="form__extra">
                单人比赛请选择「负责人」。
              </div>
            </el-form-item>

            <el-form-item :label="isTraining ? '结项时间' : '获奖时间'" required>
              <el-date-picker
                v-model="form.awardTime"
                type="date"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                class="form__control"
                :default-value="semester ? dayjs(semester.awardEndDate).toDate() : undefined"
                :disabled-date="disabledDate"
                :placeholder="isTraining ? '选择结项日期' : '选择获奖日期'"
              />
            </el-form-item>

            <el-form-item :label="isTraining ? '项目编号' : '证书编号'">
              <el-input v-model="form.certificateNo" :maxlength="100" placeholder="选填" />
            </el-form-item>

            <el-alert
              v-if="previewCredit !== null"
              class="tip form__full"
              type="info"
              show-icon
              :closable="false"
              :title="`单项预计学分 ${formatCredit(previewCredit)}`"
              :description="
                isTraining
                  ? '负责人按满分，团队成员减半，成员每年最多计分一次。'
                  : '负责人按满分，团队成员减半。同一赛事同一赛季按最高获奖级别计分，成员累计最多计分三次。'
              "
            />

            <el-form-item :label="`证明材料（${files.length}/${MAX_ATTACHMENTS}）`" required class="form__full">
              <el-upload
                drag
                multiple
                class="uploader"
                :accept="ACCEPT_ATTR"
                :show-file-list="false"
                :before-upload="onBeforeUpload"
                :http-request="customUpload"
                :disabled="saving || files.length + pendingUploads >= MAX_ATTACHMENTS"
              >
                <el-icon class="uploader__icon"><UploadFilled /></el-icon>
                <p class="uploader__title">
                  {{ files.length >= MAX_ATTACHMENTS ? '已达到上传上限' : '点击或拖拽证书到此处上传' }}
                </p>
                <p class="uploader__hint">支持 JPG / PNG / PDF，单份不超过 20MB</p>
              </el-upload>
              <p v-if="pendingUploads" class="uploader__hint uploader__status" role="status">
                正在上传 {{ pendingUploads }} 份材料…
              </p>

              <div v-if="files.length" class="uploader__files">
                <div v-for="file in files" :key="file.url" class="file">
                  <img v-if="isImage(file.url)" :src="file.url" class="file__thumb" alt="" />
                  <div v-else class="file__thumb file__thumb--pdf">
                    <el-icon><Document /></el-icon>
                  </div>
                  <div class="file__meta">
                    <span class="file__name" :title="file.name">{{ file.name }}</span>
                    <a :href="file.url" target="_blank" rel="noopener" class="file__link">查看</a>
                  </div>
                  <el-button text type="danger" size="small" :icon="Delete" @click="removeFile(file.url)" />
                </div>
              </div>
            </el-form-item>
          </div>

          <div class="form__actions">
            <el-button @click="goBack">取消</el-button>
            <el-button type="primary" :loading="saving" :disabled="!writable || pendingUploads > 0" @click="submit">
              {{ isEdit ? '保存修改' : '提交申报' }}
            </el-button>
          </div>
        </el-form>
      </template>
    </el-card>
  </div>
</template>

<style scoped>
.form-card {
  max-width: 900px;
  margin: 0 auto;
  border-radius: 12px;
  box-shadow: 0 1px 6px rgb(0 0 0 / 6%) !important;
  border: none;
}

.form-card__head {
  display: flex;
  align-items: center;
  gap: 8px;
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

.form__control {
  width: 100%;
}

.form__extra {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
  margin-top: 4px;
}

.uploader {
  width: 100%;
}

.uploader__icon {
  font-size: 32px;
  color: #1677ff;
}

.uploader__title {
  margin: 6px 0 2px;
  color: rgba(0, 0, 0, 0.88);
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
  width: 100%;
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
  color: #1677ff;
  text-decoration: none;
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
  .form__grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .form__actions {
    flex-direction: column-reverse;
  }

  .form__actions :deep(.el-button) {
    width: 100%;
  }
}
</style>
