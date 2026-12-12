<script setup lang="ts">
/**
 * 申报详情抽屉：学生端与三级审核端共用。
 * 学生看到的是「我的申报为什么被驳回」，审核角色还要看到「这是谁、哪个班」，
 * 差别只在 applicant 区块与底部操作区，因此抽成一个组件，避免两处详情各写一份后走样。
 */
import { ref, watch } from 'vue'
import {
  Alert,
  Descriptions,
  DescriptionsItem,
  Drawer,
  Empty,
  Image,
  List,
  ListItem,
  Skeleton,
  Tag,
  Timeline,
  TimelineItem,
  message,
} from 'ant-design-vue'
import { FileTextOutlined } from '@ant-design/icons-vue'

import * as applicationApi from '@/api/application'
import { ApiError } from '@/api/http'
import AiReasonList from '@/components/AiReasonList.vue'
import type { ApplicationDetail } from '@/types/api'
import { aiColor, formatCredit, formatDateTime, stateColor } from '@/utils/application'

const props = withDefaults(
  defineProps<{
    open: boolean
    applicationId: number | null
    /** 审核端为 true：展示申报人归属（姓名/学号/班级/学院） */
    showApplicant?: boolean
    width?: number
  }>(),
  { showApplicant: false, width: 560 },
)

const emit = defineEmits<{ 'update:open': [value: boolean]; loaded: [detail: ApplicationDetail] }>()

const loading = ref(false)
const detail = ref<ApplicationDetail | null>(null)

function errText(e: unknown): string {
  return e instanceof ApiError ? e.message : '加载详情失败，请稍后重试'
}

async function load(id: number): Promise<void> {
  loading.value = true
  detail.value = null
  try {
    detail.value = await applicationApi.getApplication(id)
    emit('loaded', detail.value)
  } catch (e) {
    message.error(errText(e))
    emit('update:open', false)
  } finally {
    loading.value = false
  }
}

// 抽屉打开且目标变化时拉取；关闭后保留上次内容，避免收起动画期间内容闪空
watch(
  () => [props.open, props.applicationId] as const,
  ([open, id]) => {
    if (open && id) {
      void load(id)
    }
  },
)

function isImage(url: string): boolean {
  return /\.(jpg|jpeg|png)$/i.test(url)
}

function attachmentName(url: string): string {
  const name = url.split('/').pop() ?? url
  return name.length > 24 ? `${name.slice(0, 12)}…${name.slice(-8)}` : name
}

/** 供审核端在操作成功后同步刷新抽屉内的状态与审核链 */
defineExpose({ reload: () => detail.value && load(detail.value.application.id) })
</script>

<template>
  <Drawer
    :open="open"
    title="申报详情"
    :width="width"
    placement="right"
    @close="emit('update:open', false)"
  >
    <Skeleton v-if="loading" active />

    <template v-else-if="detail">
      <div class="detail__head">
        <h3>{{ detail.application.competitionName }}</h3>
        <Tag :color="stateColor(detail.application.state)">{{ detail.application.stateText }}</Tag>
      </div>

      <Alert
        v-if="detail.application.rejectRemark"
        class="detail__alert"
        type="error"
        show-icon
        :message="`驳回原因：${detail.application.rejectRemark}`"
      />
      <Alert
        v-else-if="detail.aiResult && detail.aiResult.overall !== 'NORMAL'"
        class="detail__alert"
        :type="detail.aiResult.overall === 'ANOMALY' ? 'error' : 'warning'"
        show-icon
        :message="`AI 审核${detail.aiResult.overallText}`"
      >
        <template #description><AiReasonList :reasons="detail.aiResult.reasons" /></template>
      </Alert>

      <template v-if="showApplicant">
        <h4 class="detail__section">申报人</h4>
        <div v-if="detail.applicant" class="applicant">
          <div class="applicant__name">
            <strong>{{ detail.applicant.studentName ?? '—' }}</strong>
            <span class="applicant__no">{{ detail.applicant.studentNo }}</span>
          </div>
          <div class="applicant__meta">
            <Tag>{{ detail.applicant.className ?? '未分班' }}</Tag>
            <Tag color="blue">{{ detail.applicant.collegeName ?? '未归属学院' }}</Tag>
          </div>
        </div>
        <p v-else class="detail__text">申报人档案已不可读</p>
      </template>

      <Descriptions :column="1" bordered size="small" class="detail__desc">
        <DescriptionsItem label="项目类型">{{ detail.application.competitionType }}</DescriptionsItem>
        <DescriptionsItem
          v-if="detail.application.competitionEdition"
          :label="detail.application.competitionEdition.length === 4 ? '赛季年度' : '赛事届次'"
        >
          {{ detail.application.competitionEdition }}
        </DescriptionsItem>
        <DescriptionsItem label="项目级别">{{ detail.application.competitionLevel }}</DescriptionsItem>
        <DescriptionsItem :label="detail.application.projectCategory === 'TRAINING' ? '结项结果' : '获奖等级'">
          {{ detail.application.awardLevel }}
        </DescriptionsItem>
        <DescriptionsItem label="本人角色">{{ detail.application.position }}</DescriptionsItem>
        <DescriptionsItem :label="detail.application.projectCategory === 'TRAINING' ? '结项时间' : '获奖时间'">
          {{ detail.application.awardTime }}
        </DescriptionsItem>
        <DescriptionsItem :label="detail.application.projectCategory === 'TRAINING' ? '项目编号' : '证书编号'">
          {{ detail.application.certificateNo ?? '—' }}
        </DescriptionsItem>
        <DescriptionsItem v-if="detail.application.finalCredit != null" label="认定学分">
          {{ formatCredit(detail.application.finalCredit) }}
        </DescriptionsItem>
        <DescriptionsItem v-else-if="detail.application.creditSnapshot != null && detail.application.state !== 'FINAL_REJECTED'" label="单项预计学分">
          {{ formatCredit(detail.application.creditSnapshot) }}
        </DescriptionsItem>
        <DescriptionsItem label="申报学期">{{ detail.application.semesterName ?? '—' }}</DescriptionsItem>
        <DescriptionsItem label="提交时间">{{ formatDateTime(detail.application.createdAt) }}</DescriptionsItem>
      </Descriptions>

      <h4 class="detail__section">证明材料（{{ detail.attachmentUrls.length }}）</h4>
      <div class="attachments">
        <template v-for="url in detail.attachmentUrls" :key="url">
          <Image v-if="isImage(url)" :src="url" :width="96" class="attachments__img" />
          <a v-else :href="url" target="_blank" rel="noopener" class="attachments__file">
            <FileTextOutlined />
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
          <Tag :color="aiColor(detail.aiResult.overall)">{{ detail.aiResult.overallText }}</Tag>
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
      <Timeline v-if="detail.audits.length" class="detail__timeline">
        <TimelineItem
          v-for="audit in detail.audits"
          :key="audit.id"
          :color="audit.action === 'PASS' ? 'green' : 'red'"
        >
          <div class="audit__head">
            <strong>{{ audit.stageText }}{{ audit.actionText }}</strong>
            <span class="audit__time">{{ formatDateTime(audit.createdAt) }}</span>
          </div>
          <div class="audit__meta">审核人：{{ audit.auditorName ?? '—' }}</div>
          <div v-if="audit.remark" class="audit__remark">{{ audit.remark }}</div>
        </TimelineItem>
      </Timeline>
      <List v-else size="small">
        <ListItem>
          <Empty :image="Empty.PRESENTED_IMAGE_SIMPLE" description="尚未产生审核记录" />
        </ListItem>
      </List>
    </template>

    <!-- 审核端操作区：通过/驳回按钮由页面注入 -->
    <template v-if="$slots.actions && detail" #footer>
      <slot name="actions" :detail="detail" />
    </template>
  </Drawer>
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

.applicant__meta :deep(.ant-tag) {
  margin: 0;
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
