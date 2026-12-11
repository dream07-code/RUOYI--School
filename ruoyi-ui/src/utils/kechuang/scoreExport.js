import * as XLSX from "xlsx";
import { listAssessmentMemberScores } from "@/api/kechuang/modules/oj";
const PAGE_SIZE = 200;
function objectStatus(score) {
  if (score.sheetStatus === "SUBMITTED") {
    return score.pendingCount > 0 ? `${score.pendingCount} \u9898\u5F85\u8BC4\u5206` : "\u5DF2\u5224\u5206";
  }
  return score.sheetStatus === "DRAFT" ? "\u672A\u4EA4\u5377(\u6709\u8349\u7A3F)" : "\u672A\u4EA4\u5377";
}
function assignRanks(scores) {
  const sorted = [...scores].sort(
    (a, b) => b.totalScore - a.totalScore || Number(a.memberId) - Number(b.memberId)
  );
  const ranks = /* @__PURE__ */ new Map();
  sorted.forEach((score, index) => {
    const prev = sorted[index - 1];
    ranks.set(
      score.memberId,
      prev && prev.totalScore === score.totalScore ? ranks.get(prev.memberId) : index + 1
    );
  });
  return scores.map((score) => ranks.get(score.memberId));
}
function buildScoreRows(scores) {
  const ranks = assignRanks(scores);
  return scores.map((score, index) => ({
    \u6392\u540D: ranks[index] ?? 0,
    \u59D3\u540D: score.memberName ?? "",
    \u5B66\u53F7: score.memberStudentNo ?? "",
    \u5B8C\u6210\u6761\u76EE: `${score.completedCount} / ${score.itemCount}`,
    \u5BA2\u89C2\u9898\u72B6\u6001: objectStatus(score),
    \u603B\u5206: score.totalScore,
    \u6EE1\u5206: score.maxScore,
    \u5F97\u5206\u7387: `${score.scoreRate}%`,
    \u6700\u8FD1\u63D0\u4EA4: score.lastSubmittedAt ?? "\u672A\u63D0\u4EA4"
  }));
}
async function fetchAllScores(assessmentId) {
  const all = [];
  for (let page = 1; ; page++) {
    const data = await listAssessmentMemberScores(assessmentId, { page, size: PAGE_SIZE });
    all.push(...data.items);
    if (all.length >= data.total || data.items.length === 0) return all;
  }
}
async function exportMemberScores(assessmentId, title) {
  const rows = buildScoreRows(await fetchAllScores(assessmentId));
  const sheet = XLSX.utils.json_to_sheet(rows);
  const book = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(book, sheet, "\u6210\u7EE9");
  const stamp = new Date(Date.now() + 8 * 36e5).toISOString().slice(0, 10).replace(/-/g, "");
  XLSX.writeFile(book, `${title}-\u6210\u7EE9-${stamp}.xlsx`);
}
export {
  assignRanks,
  buildScoreRows,
  exportMemberScores
};
