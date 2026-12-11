const OJ_IMPORT_MAX_BYTES = 5 * 1024 * 1024;
const LANGUAGE_VALUES = /* @__PURE__ */ new Set(["java", "python", "cpp", "javascript", "go", "rust"]);
const FUNCTION_TYPE_VALUES = /* @__PURE__ */ new Set([
  "int",
  "long",
  "bool",
  "string",
  "int[]",
  "long[]",
  "string[]",
  "int[][]"
]);
const ARRAY_ITEM_TYPES = {
  "int[]": "int",
  "long[]": "long",
  "string[]": "string",
  "int[][]": "int[]"
};
const INT_MIN = -2147483648;
const INT_MAX = 2147483647;
const MAX_ARRAY_LENGTH = 1e5;
const PROBLEM_FIELDS = /* @__PURE__ */ new Set([
  "title",
  "summary",
  "description",
  "inputFormat",
  "outputFormat",
  "examples",
  "difficulty",
  "tags",
  "timeLimitMs",
  "memoryLimitKb",
  "allowedLanguages",
  "judgeMode",
  "functionName",
  "parameterTypes",
  "returnType",
  "assessmentTestCases",
  "practiceTestCases"
]);
function isRecord(value) {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
function isText(value, max, allowBlank = false) {
  return typeof value === "string" && value.length <= max && (allowBlank || value.trim().length > 0);
}
function isIntegerInRange(value, min, max) {
  return typeof value === "number" && Number.isInteger(value) && value >= min && value <= max;
}
function validExamples(value) {
  if (!Array.isArray(value) || value.length > 20) return false;
  return value.every((item) => {
    if (!isRecord(item)) return false;
    const keys = Object.keys(item);
    if (keys.some((key) => !["input", "output", "explanation"].includes(key))) return false;
    if (!isText(item.input, 1e4) || !isText(item.output, 1e4)) return false;
    return item.explanation === void 0 || item.explanation === null || isText(item.explanation, 2e3, true);
  });
}
function argumentMatches(type, value) {
  switch (type) {
    case "int":
      return typeof value === "number" && Number.isInteger(value) && value >= INT_MIN && value <= INT_MAX;
    case "long":
      return typeof value === "number" && Number.isInteger(value);
    case "bool":
      return typeof value === "boolean";
    case "string":
      return typeof value === "string";
    default: {
      const itemType = ARRAY_ITEM_TYPES[type];
      if (!itemType) return false;
      return Array.isArray(value) && value.length <= MAX_ARRAY_LENGTH ? value.every((element) => argumentMatches(itemType, element)) : false;
    }
  }
}
function validArguments(input, parameterTypes) {
  let parsed;
  try {
    parsed = JSON.parse(input);
  } catch {
    return false;
  }
  if (!Array.isArray(parsed) || parsed.length !== parameterTypes.length) return false;
  return parameterTypes.every((type, index) => argumentMatches(type, parsed[index]));
}
function validTestCases(value, required, parameterTypes) {
  if (value === void 0 && !required) return true;
  if (!Array.isArray(value) || value.length > 100 || required && value.length === 0) return false;
  return value.every((item) => {
    if (!isRecord(item)) return false;
    const keys = Object.keys(item);
    return keys.length === 2 && keys.every((key) => key === "input" || key === "expectedOutput") && typeof item.input === "string" && item.input.length <= 1e6 && typeof item.expectedOutput === "string" && item.expectedOutput.length <= 1e6 && validArguments(item.input, parameterTypes);
  });
}
function validProblem(value) {
  if (!isRecord(value)) return false;
  if (Object.keys(value).some((key) => !PROBLEM_FIELDS.has(key))) return false;
  if (!isText(value.title, 120) || !isText(value.summary, 300) || !isText(value.description, 2e4) || !isText(value.inputFormat, 5e3) || !isText(value.outputFormat, 5e3) || !validExamples(value.examples) || !["EASY", "MEDIUM", "HARD"].includes(String(value.difficulty))) {
    return false;
  }
  if (!Array.isArray(value.tags) || value.tags.length > 20) return false;
  if (!value.tags.every((tag) => isText(tag, 40))) return false;
  if (!isIntegerInRange(value.timeLimitMs, 100, 3e4) || !isIntegerInRange(value.memoryLimitKb, 1024, 1048576) || !Array.isArray(value.allowedLanguages) || value.allowedLanguages.length < 1 || value.allowedLanguages.length > 6 || !value.allowedLanguages.every((language) => typeof language === "string" && LANGUAGE_VALUES.has(language))) {
    return false;
  }
  if (value.judgeMode !== void 0 && value.judgeMode !== "FUNCTION") return false;
  if (typeof value.functionName !== "string" || !/^[A-Za-z_][A-Za-z0-9_]{0,63}$/.test(value.functionName)) {
    return false;
  }
  if (!Array.isArray(value.parameterTypes) || value.parameterTypes.length > 4 || !value.parameterTypes.every(
    (type) => typeof type === "string" && FUNCTION_TYPE_VALUES.has(type)
  )) {
    return false;
  }
  if (typeof value.returnType !== "string" || !FUNCTION_TYPE_VALUES.has(value.returnType)) {
    return false;
  }
  return validTestCases(value.assessmentTestCases, true, value.parameterTypes) && validTestCases(value.practiceTestCases, false, value.parameterTypes);
}
function error(index, code) {
  return { index, code };
}
function parseOjImportJson(text) {
  if (new TextEncoder().encode(text).length > OJ_IMPORT_MAX_BYTES) {
    return { payload: null, errors: [error(0, "REQUEST_TOO_LARGE")] };
  }
  let root;
  try {
    root = JSON.parse(text);
  } catch {
    return { payload: null, errors: [error(0, "INVALID_JSON")] };
  }
  if (!isRecord(root) || Object.keys(root).length !== 1 || !Array.isArray(root.problems)) {
    return { payload: null, errors: [error(0, "INVALID_IMPORT")] };
  }
  const rawProblems = root.problems;
  if (rawProblems.length === 0) {
    return { payload: null, errors: [error(0, "INVALID_IMPORT")] };
  }
  if (rawProblems.length > 100) {
    return { payload: null, errors: [error(0, "TOO_MANY_PROBLEMS")] };
  }
  const errors = [];
  const problems = [];
  const titles = /* @__PURE__ */ new Set();
  rawProblems.forEach((item, index) => {
    if (!validProblem(item)) {
      errors.push(error(index, "INVALID_PROBLEM"));
      return;
    }
    const title = item.title.trim().toLocaleLowerCase();
    if (titles.has(title)) {
      errors.push(error(index, "DUPLICATE_TITLE"));
      return;
    }
    titles.add(title);
    problems.push(item);
  });
  if (errors.length > 0) return { payload: null, errors };
  return { payload: { problems }, errors };
}
async function readOjImportFile(file) {
  if (file.size > OJ_IMPORT_MAX_BYTES) {
    return { payload: null, errors: [error(0, "REQUEST_TOO_LARGE")] };
  }
  return parseOjImportJson(await file.text());
}
export {
  OJ_IMPORT_MAX_BYTES,
  parseOjImportJson,
  readOjImportFile
};
