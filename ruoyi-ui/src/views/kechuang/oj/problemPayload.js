function toExamples(examples) {
  return examples.filter((item) => item.input.trim() || item.output.trim()).map((item) => ({
    input: item.input,
    output: item.output,
    explanation: item.explanation.trim() || null
  }));
}
function basePayload(form) {
  const functionMode = form.judgeMode === "FUNCTION";
  return {
    judgeMode: form.judgeMode,
    functionName: functionMode ? form.functionName.trim() : null,
    parameterTypes: functionMode ? [...form.parameterTypes] : null,
    returnType: functionMode ? form.returnType : null,
    title: form.title.trim(),
    summary: form.summary.trim(),
    description: form.description.trim(),
    inputFormat: form.inputFormat.trim(),
    outputFormat: form.outputFormat.trim(),
    examples: toExamples(form.examples),
    difficulty: form.difficulty,
    tags: form.tagsText.split(",").map((item) => item.trim()).filter(Boolean),
    timeLimitMs: form.timeLimitMs,
    memoryLimitKb: form.memoryLimitKb,
    allowedLanguages: [...form.allowedLanguages]
  };
}
function normalizedPracticeTestCases(rows) {
  return rows.filter((row) => row.input !== "" || row.expectedOutput !== "").map((row) => ({ input: row.input, expectedOutput: row.expectedOutput }));
}
function buildCreateProblemPayload(form) {
  return {
    ...basePayload(form),
    judgeMode: "FUNCTION",
    assessmentTestCases: form.assessmentTestCases.map((row) => ({
      input: row.input,
      expectedOutput: row.expectedOutput
    })),
    practiceTestCases: normalizedPracticeTestCases(form.practiceTestCases)
  };
}
function buildUpdateProblemPayload(version, form) {
  return {
    version,
    ...basePayload(form),
    assessmentTestCases: form.assessmentTestCases.map((row) => ({
      input: row.input,
      expectedOutput: row.expectedOutput
    })),
    practiceTestCases: normalizedPracticeTestCases(form.practiceTestCases)
  };
}
function validateProblemTestCaseForm(assessmentTestCases, practiceTestCases) {
  if (assessmentTestCases.length < 1) return "\u81F3\u5C11\u9700\u8981 1 \u4E2A\u6B63\u5F0F\u8003\u6838\u6D4B\u8BD5\u70B9";
  if (assessmentTestCases.length > 100) return "\u6B63\u5F0F\u8003\u6838\u6D4B\u8BD5\u70B9\u6700\u591A 100 \u4E2A";
  if (practiceTestCases.length > 100) return "\u7EC3\u4E60\u6D4B\u8BD5\u70B9\u6700\u591A 100 \u4E2A";
  if ([...assessmentTestCases, ...practiceTestCases].some(
    (row) => typeof row.input !== "string" || typeof row.expectedOutput !== "string"
  )) {
    return "\u6D4B\u8BD5\u70B9\u8F93\u5165\u548C\u671F\u671B\u8F93\u51FA\u5FC5\u987B\u662F\u6587\u672C";
  }
  return null;
}
function validateFunctionProblemForm(form) {
  if (form.judgeMode !== "FUNCTION") return null;
  if (!/^[A-Za-z_][A-Za-z0-9_]{0,63}$/.test(form.functionName.trim())) {
    return "\u51FD\u6570\u6A21\u5F0F\u4E0B\u8BF7\u586B\u5199\u5408\u6CD5\u7684\u51FD\u6570\u540D\uFF08\u5B57\u6BCD\u6216\u4E0B\u5212\u7EBF\u5F00\u5934\uFF09";
  }
  if (!form.returnType) return "\u51FD\u6570\u6A21\u5F0F\u4E0B\u8BF7\u9009\u62E9\u8FD4\u56DE\u7C7B\u578B";
  for (const [label, rows] of [
    ["\u6B63\u5F0F\u8003\u6838\u6D4B\u8BD5\u70B9", form.assessmentTestCases],
    ["\u7EC3\u4E60\u6D4B\u8BD5\u70B9", form.practiceTestCases]
  ]) {
    for (const [index, row] of rows.entries()) {
      let parsed;
      try {
        parsed = JSON.parse(row.input);
      } catch {
        return `${label} ${index + 1} \u7684\u53C2\u6570\u5FC5\u987B\u662F JSON \u6570\u7EC4\uFF0C\u4F8B\u5982 [10]`;
      }
      if (!Array.isArray(parsed) || parsed.length !== form.parameterTypes.length) {
        return `${label} ${index + 1} \u7684\u53C2\u6570\u4E2A\u6570\u5E94\u4E3A ${form.parameterTypes.length} \u4E2A`;
      }
    }
  }
  return null;
}
export {
  buildCreateProblemPayload,
  buildUpdateProblemPayload,
  validateFunctionProblemForm,
  validateProblemTestCaseForm
};
