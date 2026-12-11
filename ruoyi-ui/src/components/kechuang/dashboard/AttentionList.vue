<script setup>
defineProps(["items"]);
const TYPE_LABELS = {
  SCORING_FAILED: "\u8BC4\u5206\u5931\u8D25",
  PENDING_REVIEW: "\u5F85\u4EBA\u5DE5\u590D\u6838",
  PENDING_OJ: "\u5F85 OJ \u5224\u5B9A",
  INACTIVITY_RISK: "\u63D0\u4EA4\u98CE\u9669"
};
function formatTime(value) {
  if (!value) return "\u2014";
  return new Intl.DateTimeFormat("zh-CN", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  }).format(new Date(value));
}
</script>

<template>
  <ul class="attention-list">
    <li v-for="item in items" :key="`${item.type}-${item.memberId}-${item.occurredAt}`">
      <div class="attention-main">
        <strong>{{ TYPE_LABELS[item.type] }}</strong>
        <span>{{ item.displayName }} · {{ item.directionName }}</span>
      </div>
      <div class="attention-meta">
        <span>{{ item.status }}</span>
        <time>{{ formatTime(item.occurredAt) }}</time>
      </div>
    </li>
  </ul>
</template>

<style scoped>
.attention-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.attention-list li {
  display: flex;
  min-height: 58px;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 11px 0;
  border-bottom: 1px solid var(--app-border);
}

.attention-list li:last-child {
  border-bottom: 0;
}

.attention-main,
.attention-meta {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.attention-main strong {
  color: var(--app-ink);
  font-size: 12px;
}

.attention-main span,
.attention-meta {
  color: var(--app-muted);
  font-size: 10px;
}

.attention-main span {
  margin-top: 4px;
}

.attention-meta {
  align-items: flex-end;
  flex: 0 0 auto;
  text-align: right;
}

.attention-meta span {
  color: var(--app-ink);
  font-weight: 650;
}

.attention-meta time {
  margin-top: 4px;
}

@media (max-width: 480px) {
  .attention-list li {
    align-items: flex-start;
    flex-direction: column;
  }

  .attention-meta {
    align-items: flex-start;
    text-align: left;
  }
}
</style>
