const ASSESSMENT_STATUS_META = {
  DRAFT: { label: "\u8349\u7A3F", type: "info" },
  PUBLISHED: { label: "\u5DF2\u53D1\u5E03", type: "success" },
  CLOSED: { label: "\u5DF2\u5173\u95ED", type: "warning" },
  ARCHIVED: { label: "\u5DF2\u5F52\u6863", type: "info" }
};
const PROBLEM_STATUS_META = {
  DRAFT: { label: "\u8349\u7A3F", type: "info" },
  PUBLISHED: { label: "\u5DF2\u53D1\u5E03", type: "success" },
  RETIRED: { label: "\u5DF2\u9000\u5F79", type: "danger" }
};
const SUBMISSION_STATUS_META = {
  RECEIVED: { label: "\u5DF2\u63A5\u6536", type: "info" },
  JUDGING: { label: "\u5224\u5B9A\u4E2D", type: "warning" },
  JUDGED: { label: "\u5DF2\u5224\u5B9A", type: "success" },
  FAILED: { label: "\u5224\u5B9A\u5931\u8D25", type: "danger" },
  NEEDS_REVIEW: { label: "\u5F85\u4EBA\u5DE5\u590D\u6838", type: "warning" }
};
const VERDICT_META = {
  ACCEPTED: { label: "\u901A\u8FC7", type: "success" },
  WRONG_ANSWER: { label: "\u7B54\u6848\u9519\u8BEF", type: "danger" },
  TIME_LIMIT_EXCEEDED: { label: "\u8D85\u65F6", type: "warning" },
  MEMORY_LIMIT_EXCEEDED: { label: "\u8D85\u5185\u5B58", type: "warning" },
  RUNTIME_ERROR: { label: "\u8FD0\u884C\u9519\u8BEF", type: "danger" },
  COMPILATION_ERROR: { label: "\u7F16\u8BD1\u9519\u8BEF", type: "danger" },
  INTERNAL_ERROR: { label: "\u5185\u90E8\u9519\u8BEF", type: "info" }
};
const REVIEW_STATUS_META = {
  ACTIVE: { label: "\u751F\u6548\u4E2D", type: "success" },
  SUPERSEDED: { label: "\u5DF2\u88AB\u66FF\u4EE3", type: "info" }
};
const SCORE_SOURCE_META = {
  HUMAN: { label: "\u4EBA\u5DE5\u8C03\u6574", type: "primary" },
  AUTO: { label: "\u6309\u6D4B\u8BD5\u70B9", type: "success" },
  PENDING: { label: "\u5F85\u8BC4\u5206", type: "warning" }
};
const RESULT_STATUS_META = {
  PENDING: { label: "\u5904\u7406\u4E2D", type: "warning" },
  COMPLETE: { label: "\u5DF2\u5B8C\u6210", type: "success" },
  NEEDS_REVIEW: { label: "\u5F85\u590D\u6838", type: "danger" }
};
const LANGUAGE_LABELS = {
  java: "Java",
  python: "Python",
  cpp: "C++",
  javascript: "JavaScript",
  go: "Go",
  rust: "Rust"
};
const DIFFICULTY_META = {
  EASY: { label: "\u7B80\u5355", type: "success" },
  MEDIUM: { label: "\u4E2D\u7B49", type: "warning" },
  HARD: { label: "\u56F0\u96BE", type: "danger" }
};
function assessmentStatusMeta(status) {
  return ASSESSMENT_STATUS_META[status];
}
function problemStatusMeta(status) {
  return PROBLEM_STATUS_META[status];
}
function submissionStatusMeta(status) {
  return SUBMISSION_STATUS_META[status];
}
function verdictMeta(verdict) {
  return VERDICT_META[verdict];
}
function reviewStatusMeta(status) {
  return REVIEW_STATUS_META[status];
}
function scoreSourceMeta(source) {
  return SCORE_SOURCE_META[source];
}
function resultStatusMeta(status) {
  return RESULT_STATUS_META[status];
}
function languageLabel(language) {
  return LANGUAGE_LABELS[language];
}
function difficultyMetaLabel(difficulty) {
  return DIFFICULTY_META[difficulty];
}
function scoreLabel(score) {
  return score === null ? "\u5F85\u8BC4\u5206" : `${score} \u5206`;
}
function memberNameLabel(member) {
  const name = member.memberName?.trim();
  if (!name) return member.memberId;
  const studentNo = member.memberStudentNo?.trim();
  return studentNo ? `${name}\uFF08${studentNo}\uFF09` : name;
}
export {
  ASSESSMENT_STATUS_META,
  DIFFICULTY_META,
  LANGUAGE_LABELS,
  PROBLEM_STATUS_META,
  RESULT_STATUS_META,
  REVIEW_STATUS_META,
  SCORE_SOURCE_META,
  SUBMISSION_STATUS_META,
  VERDICT_META,
  assessmentStatusMeta,
  difficultyMetaLabel,
  languageLabel,
  memberNameLabel,
  problemStatusMeta,
  resultStatusMeta,
  reviewStatusMeta,
  scoreLabel,
  scoreSourceMeta,
  submissionStatusMeta,
  verdictMeta
};
