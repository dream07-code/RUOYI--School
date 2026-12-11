const SCORE_STATUS_META = {
  NOT_REQUESTED: { label: "\u672A\u63D0\u4EA4\u8BC4\u5206", type: "info" },
  QUEUED: { label: "\u8BC4\u5206\u6392\u961F\u4E2D", type: "warning" },
  PROCESSING: { label: "\u8BC4\u5206\u4E2D", type: "warning" },
  SCORED: { label: "\u5DF2\u8BC4\u5206", type: "success" },
  RETRYING: { label: "\u8BC4\u5206\u91CD\u8BD5\u4E2D", type: "warning" },
  REVIEW_REQUIRED: { label: "\u5F85\u4EBA\u5DE5\u590D\u6838", type: "danger" },
  MANUAL: { label: "\u4EBA\u5DE5\u8BC4\u5206", type: "primary" }
};
const REPORT_STATUS_META = {
  DRAFT: { label: "\u8349\u7A3F", type: "info" },
  SUBMITTED: { label: "\u5DF2\u63D0\u4EA4", type: "success" }
};
function reportStatusMeta(status) {
  return REPORT_STATUS_META[status];
}
function scoreStatusMeta(status) {
  return SCORE_STATUS_META[status];
}
function finalScoreLabel(score, scoreStatus) {
  if (score !== null) return String(score);
  return SCORE_STATUS_META[scoreStatus].label;
}
export {
  REPORT_STATUS_META,
  SCORE_STATUS_META,
  finalScoreLabel,
  reportStatusMeta,
  scoreStatusMeta
};
