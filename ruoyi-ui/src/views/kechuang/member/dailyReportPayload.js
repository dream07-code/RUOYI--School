function optionalTrimmed(value) {
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : void 0;
}
function buildCreateDailyReportPayload(form) {
  const payload = {
    learningContent: form.learningContent.trim()
  };
  const gains = optionalTrimmed(form.gains);
  const problems = optionalTrimmed(form.problems);
  if (gains !== void 0) payload.gains = gains;
  if (problems !== void 0) payload.problems = problems;
  if ((form.images ?? []).length) payload.images = form.images;
  return payload;
}
function buildUpdateDailyReportPayload(version, form) {
  return {
    version,
    learningContent: form.learningContent.trim(),
    gains: form.gains.trim(),
    problems: form.problems.trim() || null,
    images: form.images ?? []
  };
}
function validateDailyReportForm(form) {
  const errors = {};
  const learningContent = form.learningContent.trim();
  const gains = form.gains.trim();
  const problems = form.problems.trim();
  if (learningContent.length === 0) {
    errors.learningContent = "\u5B66\u4E60\u5185\u5BB9\u4E0D\u80FD\u4E3A\u7A7A";
  } else if (learningContent.length > 1e4) {
    errors.learningContent = "\u5B66\u4E60\u5185\u5BB9\u4E0D\u80FD\u8D85\u8FC7 10000 \u5B57";
  }
  if (gains.length > 1e4) {
    errors.gains = "\u6536\u83B7\u4E0D\u80FD\u8D85\u8FC7 10000 \u5B57";
  }
  if (problems.length > 5e3) {
    errors.problems = "\u9047\u5230\u7684\u95EE\u9898\u4E0D\u80FD\u8D85\u8FC7 5000 \u5B57";
  }
  return errors;
}
export {
  buildCreateDailyReportPayload,
  buildUpdateDailyReportPayload,
  validateDailyReportForm
};
