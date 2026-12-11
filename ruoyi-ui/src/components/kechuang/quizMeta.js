const QUIZ_TYPE_META = {
  SINGLE_CHOICE: { label: "\u5355\u9009", type: "primary" },
  MULTI_CHOICE: { label: "\u591A\u9009", type: "warning" },
  TRUE_FALSE: { label: "\u5224\u65AD", type: "success" },
  FILL_BLANK: { label: "\u586B\u7A7A", type: "info" }
};
const QUIZ_STATUS_META = {
  DRAFT: { label: "\u8349\u7A3F", type: "info" },
  PUBLISHED: { label: "\u5DF2\u53D1\u5E03", type: "success" },
  RETIRED: { label: "\u5DF2\u505C\u7528", type: "danger" }
};
function optionLetter(index) {
  return String.fromCharCode("A".charCodeAt(0) + index);
}
function quizAnswerPreview(question) {
  switch (question.type) {
    case "SINGLE_CHOICE":
      return `\u7B54\u6848 ${question.answer}`;
    case "MULTI_CHOICE":
      return `\u7B54\u6848 ${question.answer.join("")}`;
    case "TRUE_FALSE":
      return question.answer ? "\u7B54\u6848 \u5BF9" : "\u7B54\u6848 \u9519";
    case "FILL_BLANK": {
      const alternatives = question.answer;
      return alternatives.length > 1 ? `${alternatives[0]} \u7B49 ${alternatives.length} \u4E2A\u5907\u9009` : alternatives[0] ?? "";
    }
    default:
      return "";
  }
}
export {
  QUIZ_STATUS_META,
  QUIZ_TYPE_META,
  optionLetter,
  quizAnswerPreview
};
