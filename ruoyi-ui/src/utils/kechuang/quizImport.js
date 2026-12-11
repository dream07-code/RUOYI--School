import * as XLSX from "xlsx";
const QUIZ_IMPORT_HEADERS = [
  "\u9898\u578B",
  "\u9898\u5E72",
  "\u9009\u9879A",
  "\u9009\u9879B",
  "\u9009\u9879C",
  "\u9009\u9879D",
  "\u9009\u9879E",
  "\u9009\u9879F",
  "\u7B54\u6848",
  "\u89E3\u6790",
  "\u6807\u7B7E"
];
const TYPE_BY_LABEL = {
  \u5355\u9009: "SINGLE_CHOICE",
  \u591A\u9009: "MULTI_CHOICE",
  \u5224\u65AD: "TRUE_FALSE",
  \u586B\u7A7A: "FILL_BLANK"
};
const OPTION_LETTERS = ["A", "B", "C", "D", "E", "F"];
function buildQuizTemplateAoA() {
  return [[...QUIZ_IMPORT_HEADERS]];
}
function downloadQuizImportTemplate() {
  const sheet = XLSX.utils.aoa_to_sheet(buildQuizTemplateAoA());
  const workbook = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(workbook, sheet, "\u5BA2\u89C2\u9898");
  XLSX.writeFile(workbook, "\u5BA2\u89C2\u9898\u6279\u91CF\u5BFC\u5165\u6A21\u677F.xlsx");
}
async function readQuizImportFile(file) {
  const buf = await file.arrayBuffer();
  const workbook = XLSX.read(buf, { type: "array" });
  const sheet = workbook.Sheets[workbook.SheetNames[0] ?? ""];
  if (!sheet) throw new Error("NO_SHEET");
  const matrix = XLSX.utils.sheet_to_json(sheet, { header: 1, raw: false, defval: "" });
  return parseQuizImportRows(matrix);
}
function parseQuizImportRows(matrix) {
  if (matrix.length === 0) return [];
  const first = (matrix[0] ?? []).map((c) => String(c ?? "").trim());
  const startIndex = first.includes("\u9898\u578B") ? 1 : 0;
  const rows = [];
  for (let i = startIndex; i < matrix.length; i++) {
    const cells = (matrix[i] ?? []).map((c) => String(c ?? "").trim());
    if (!cells.some((c) => c !== "")) continue;
    rows.push(parseRow(i + 1, cells));
  }
  return rows;
}
function parseRow(line, cells) {
  const typeLabel = cells[0] ?? "";
  const stem = cells[1] ?? "";
  const options = cells.slice(2, 8).filter((c) => c !== "");
  const answer = cells[8] ?? "";
  const analysis = cells[9] ?? "";
  const tags = (cells[10] ?? "").split(/[、,，]/).map((tag) => tag.trim()).filter((tag) => tag.length > 0);
  const type = TYPE_BY_LABEL[typeLabel];
  if (!type) return { line, payload: null, error: `\u672A\u77E5\u9898\u578B\u300C${typeLabel}\u300D\uFF0C\u5E94\u4E3A \u5355\u9009/\u591A\u9009/\u5224\u65AD/\u586B\u7A7A` };
  if (stem === "") return { line, payload: null, error: "\u9898\u5E72\u4E3A\u7A7A" };
  if (type === "TRUE_FALSE") {
    if (answer !== "\u5BF9" && answer !== "\u9519") {
      return { line, payload: null, error: "\u5224\u65AD\u9898\u7B54\u6848\u987B\u586B \u5BF9 \u6216 \u9519" };
    }
    return { line, payload: buildPayload(type, stem, null, answer === "\u5BF9", analysis, tags), error: null };
  }
  if (type === "FILL_BLANK") {
    const alternatives = answer.split("|").map((a) => a.trim()).filter((a) => a.length > 0);
    if (alternatives.length === 0) return { line, payload: null, error: "\u586B\u7A7A\u9898\u7B54\u6848\u4E3A\u7A7A" };
    return { line, payload: buildPayload(type, stem, null, alternatives, analysis, tags), error: null };
  }
  if (options.length < 2) return { line, payload: null, error: "\u9009\u62E9\u9898\u81F3\u5C11\u9700\u8981 2 \u4E2A\u975E\u7A7A\u9009\u9879" };
  const bound = options.length;
  if (type === "SINGLE_CHOICE") {
    if (!/^[A-F]$/.test(answer) || OPTION_LETTERS.indexOf(answer) >= bound) {
      return { line, payload: null, error: `\u5355\u9009\u7B54\u6848\u987B\u4E3A A\u2013${OPTION_LETTERS[bound - 1]} \u4E2D\u7684\u5355\u4E2A\u5B57\u6BCD` };
    }
    return { line, payload: buildPayload(type, stem, options, answer, analysis, tags), error: null };
  }
  if (!/^[A-F]+$/.test(answer)) return { line, payload: null, error: "\u591A\u9009\u7B54\u6848\u987B\u4E3A A\u2013F \u7684\u5B57\u6BCD\u4E32\uFF0C\u5982 ABD" };
  const letters = [...new Set(answer.split(""))].sort();
  if (letters.length !== answer.length) return { line, payload: null, error: "\u591A\u9009\u7B54\u6848\u542B\u91CD\u590D\u5B57\u6BCD" };
  if (letters.some((l) => OPTION_LETTERS.indexOf(l) >= bound)) {
    return { line, payload: null, error: `\u591A\u9009\u7B54\u6848\u8D85\u51FA\u9009\u9879\u8303\u56F4 A\u2013${OPTION_LETTERS[bound - 1]}` };
  }
  return { line, payload: buildPayload(type, stem, options, letters, analysis, tags), error: null };
}
function buildPayload(type, stem, options, answer, analysis, tags) {
  return {
    type,
    stem,
    options,
    answer,
    analysis: analysis === "" ? null : analysis,
    tags
  };
}
export {
  QUIZ_IMPORT_HEADERS,
  buildQuizTemplateAoA,
  downloadQuizImportTemplate,
  parseQuizImportRows,
  readQuizImportFile
};
