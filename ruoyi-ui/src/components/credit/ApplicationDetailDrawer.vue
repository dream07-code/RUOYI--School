<script setup>
import { computed, ref, watch } from 'vue'
import { Document } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import * as applicationApi from '@/api/credit/application'
import { ApiError } from '@/api/credit/http'
import AiReasonList from '@/components/credit/AiReasonList.vue'
import { aiTagType, formatCredit, formatDateTime, stateTagType } from '@/utils/credit/application'

const props = defineProps({
  open: { type: Boolean, default: false },
  applicationId: { type: Number, default: null },
  showApplicant: { type: Boolean, default: false },
  width: { type: Number, default: 560 },
})

const emit = defineEmits(['update:open', 'loaded'])

const loading = ref(false)
const detail = ref(null)

const drawerOpen = computed({
  get: () => props.open,
  set: (val) => emit('update:open', val),
})

const imageUrls = computed(() =>
  (detail.value?.attachmentUrls ?? []).filter((url) => isImage(url)),
)

function errText(e) {
  return e instanceof ApiError ? e.message : '加载详情失败，请稍后重试'
}

async function load(id) {
  loading.value = true
  detail.value = null
  try {
    detail.value = await applicationApi.getApplication(id)
    emit('loaded', detail.value)
  } catch (e) {
    ElMessage.error(errText(e))
    emit('update:open', false)
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.open, props.applicationId],
  ([open, id]) => {
    if (open && id) {
      void load(id)
    }
  },
)

function isImage(url) {
  return /\.(jpg|jpeg|png)$/i.test(url)
}

function attachmentName(url) {
  const name = url.split('/').pop() ?? url
  return name.length > 24 ? `${name.slice(0, 12)}…${name.slice(-8)}` : name
}

defineExpose({ reload: () => detail.value && load(detail.value.application.id) })
</script>

<template>
  <el-drawer
    v-model="drawerOpen"
    title="申报详情"
    :size="width"
    direction="rtl"
  >
    <el-skeleton v-if="loading" animated :rows="8" />

    <template v-else-if="detail">
      <div class="detail__head">
        <h3>{{ detail.application.competitionName }}</h3>
        <el-tag :type="stateTagType(detail.application.state)">{{ detail.application.stateText }}</el-tag>
      </div>

      <el-alert
        v-if="detail.application.rejectRemark"
        class="detail__alert"
        type="error"
        show-icon
        :closable="false"
        :title="`驳回原因：${detail.application.rejectRemark}`"
      />
      <el-alert
        v-else-if="detail.aiResult && detail.aiResult.overall !== 'NORMAL'"
        class="detail__alert"
        :type="detail.aiResult.overall === 'ANOMALY' ? 'error' : 'warning'"
        show-icon
        :closable="false"
        :title="`AI 审核${detail.aiResult.overallText}`"
      >
        <template #default><AiReasonList :reasons="detail.aiResult.reasons" /></template>
      </el-alert>

      <template v-if="showApplicant">
        <h4 class="detail__section">申报人</h4>
        <div v-if="detail.applicant" class="applicant">
          <div class="applicant__name">
            <strong>{{ detail.applicant.studentName ?? '—' }}</strong>
            <span class="applicant__no">{{ detail.applicant.studentNo }}</span>
          </div>
          <div class="applicant__meta">
            <el-tag type="info">{{ detail.applicant.className ?? '未分班' }}</el-tag>
            <el-tag type="primary">{{ detail.applicant.collegeName ?? '未归属学院' }}</el-tag>
          </div>
        </div>
        <p v-else class="detail__text">申报人档案已不可读</p>
      </template>

      <el-descriptions :column="1" border size="small" class="detail__desc">
        <el-descriptions-item label="项目类型">{{ detail.application.competitionType }}</el-descriptions-item>
        <el-descriptions-item
          v-if="detail.application.competitionEdition"
          :label="detail.application.competitionEdition.length === 4 ? '赛季年度' : '赛事届次'"
        >
          {{ detail.application.competitionEdition }}
        </el-descriptions-item>
        <el-descriptions-item label="项目级别">{{ detail.application.competitionLevel }}</el-descriptions-item>
        <el-descriptions-item :label="detail.application.projectCategory === 'TRAINING' ? '结项结果' : '获奖等级'">
          {{ detail.application.awardLevel }}
        </el-descriptions-item>
        <el-descriptions-item label="本人角色">{{ detail.application.position }}</el-descriptions-item>
        <el-descriptions-item :label="detail.application.projectCategory === 'TRAINING' ? '结项时间' : '获奖时间'">
          {{ detail.application.awardTime }}
        </el-descriptions-item>
        <el-descriptions-item :label="detail.application.projectCategory === 'TRAINING' ? '项目编号' : '证书编号'">
          {{ detail.application.certificateNo ?? '—' }}
        </el-descriptions-item>
        <el-descriptions-item v-if="detail.application.finalCredit != null" label="认定学分">
          {{ formatCredit(detail.application.finalCredit) }}
        </el-descriptions-item>
        <el-descriptions-item
          v-else-if="detail.application.creditSnapshot != null && detail.application.state !== 'FINAL_REJECTED'"
          label="单项预计学分"
        >
          {{ formatCredit(detail.application.creditSnapshot) }}
        </el-descriptions-item>
        <el-descriptions-item label="申报学期">{{ detail.application.semesterName ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ formatDateTime(detail.application.createdAt) }}</el-descriptions-item>
      </el-descriptions>

      <h4 class="detail__section">证明材料（{{ detail.attachmentUrls.length }}）</h4>
      <div class="attachments">
        <template v-for="url in detail.attachmentUrls" :key="url">
          <el-image
            v-if="isImage(url)"
            :src="url"
            :preview-src-list="imageUrls"
            fit="cover"
            class="attachments__img"
          />
          <a v-else :href="url" target="_blank" rel="noopener" class="attachments__file">
            <el-icon><Document /></el-icon>
            <span>{{ attachmentName(url) }}</span>
          </a>
        </template>
        <span v-if="detail.attachmentUrls.length === 0" class="attachments__empty">无附件</span>
      </div>

      <template v-if="detail.resubmitRemark">
        <h4 class="detail__section">重提说明</h4>
        <p class="detail__text">{{ detail.resubmitRemark }}</p>
      </template>

      <template v-if="detail.aiResult">
        <h4 class="detail__section">AI 审核结果</h4>
        <div class="detail__ai">
          <el-tag :type="aiTagType(detail.aiResult.overall)">{{ detail.aiResult.overallText }}</el-tag>
          <span class="detail__ai-time">{{ formatDateTime(detail.aiResult.createdAt) }}</span>
        </div>
        <p
          v-if="detail.aiResult.dimensions?.structured?.provider === 'mimo-vision' && detail.aiResult.dimensions.structured.available"
          class="detail__text"
        >已从证书原图提取审核字段，补充文字识别结果。</p>
        <template v-if="detail.aiResult.dimensions?.competitionLevelCheck">
          <p class="detail__text">
            视觉赛段 {{ detail.aiResult.dimensions.competitionLevelCheck.visual?.level ?? '未确认' }}
            <span v-if="detail.aiResult.dimensions.competitionLevelCheck.visual">
              （{{ detail.aiResult.dimensions.competitionLevelCheck.visual.evidence }}）
            </span>
          </p>
          <p class="detail__text">
            OCR 赛段 {{ detail.aiResult.dimensions.competitionLevelCheck.ocr?.level ?? '未确认' }}
            <span v-if="detail.aiResult.dimensions.competitionLevelCheck.ocr">
              （{{ detail.aiResult.dimensions.competitionLevelCheck.ocr.evidence }}）
            </span>
          </p>
        </template>
        <AiReasonList
          v-if="detail.application.rejectRemark || detail.aiResult.overall === 'NORMAL'"
          :reasons="detail.aiResult.reasons"
        />
      </template>

      <h4 class="detail__section">审核记录</h4>
      <el-timeline v-if="detail.audits.length" class="detail__timeline">
        <el-timeline-item
          v-for="audit in detail.audits"
          :key="audit.id"
          :type="audit.action === 'PASS' ? 'success' : 'danger'"
        >
          <div class="audit__head">
            <strong>{{ audit.stageText }}{{ audit.actionText }}</strong>
            <span class="audit__time">{{ formatDateTime(audit.createdAt) }}</span>
          </div>
          <div class="audit__meta">审核人：{{ audit.auditorName ?? '—' }}</div>
          <div v-if="audit.remark" class="audit__remark">{{ audit.remark }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="尚未产生审核记录" :image-size="60" />
    </template>

    <template v-if="$slots.actions && detail" #footer>
      <slot name="actions" :detail="detail" />
    </template>
  </el-drawer>
</template>

<style scoped>
.detail__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.detail__head h3 {
  margin: 0;
  font-size: 16px;
}

.detail__alert {
  margin-top: 12px;
  border-radius: 8px;
}

.applicant {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  padding: 10px 12px;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
}

.applicant__name {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.applicant__no {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.applicant__meta {
  display: flex;
  gap: 6px;
}

.detail__desc {
  margin-top: 16px;
}

.detail__section {
  margin: 20px 0 8px;
  font-size: 14px;
  font-weight: 600;
}

.attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.attachments__img {
  width: 96px;
  height: 96px;
  border-radius: 8px;
  overflow: hidden;
}

.attachments__file {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  font-size: 12px;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  color: #1677ff;
  text-decoration: none;
}

.attachments__empty,
.detail__text {
  font-size: 13px;
  color: rgb(0 0 0 / 65%);
}

.detail__ai {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.detail__ai-time,
.audit__time {
  font-size: 12px;
  color: rgb(0 0 0 / 45%);
}

.detail__timeline {
  margin-top: 8px;
  padding-left: 4px;
}

.audit__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.audit__meta,
.audit__remark {
  font-size: 12px;
  color: rgb(0 0 0 / 65%);
}
</style>
