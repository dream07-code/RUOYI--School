import { API_PREFIX, get, patch, post, postWithoutIdempotency } from "../client";
const ASSESSMENTS = `${API_PREFIX}/assessments`;
const PROBLEMS = `${API_PREFIX}/assessment-problems`;
const SUBMISSIONS = `${API_PREFIX}/assessment-submissions`;
const PRACTICE_ATTEMPTS = `${API_PREFIX}/practice-attempts`;
const AI_GENERATE_PROBLEM = `${API_PREFIX}/ai-generate-problem`;
const MISTAKE_BOOK = `${API_PREFIX}/mistake-book`;
const AI_GENERATE_TIMEOUT_MS = 18e4;
async function listAssessments() {
  return get(ASSESSMENTS);
}
async function createAssessment(payload, idempotencyKey) {
  return post(ASSESSMENTS, payload, { idempotencyKey });
}
async function getAssessment(assessmentId) {
  return get(`${ASSESSMENTS}/${assessmentId}`);
}
async function updateAssessment(assessmentId, payload) {
  return patch(`${ASSESSMENTS}/${assessmentId}`, payload);
}
async function publishAssessment(assessmentId, payload, idempotencyKey) {
  return post(`${ASSESSMENTS}/${assessmentId}/publish`, payload, { idempotencyKey });
}
async function closeAssessment(assessmentId, payload, idempotencyKey) {
  return post(`${ASSESSMENTS}/${assessmentId}/close`, payload, { idempotencyKey });
}
async function listAssessmentProblems(query = {}) {
  return get(PROBLEMS, { params: query });
}
async function generateAiProblem(payload) {
  return postWithoutIdempotency(AI_GENERATE_PROBLEM, payload, {
    timeout: AI_GENERATE_TIMEOUT_MS
  });
}
async function cancelAiGeneration(requestId) {
  return postWithoutIdempotency(`${AI_GENERATE_PROBLEM}/cancel`, {
    requestId
  });
}
async function createAssessmentProblem(payload, idempotencyKey) {
  return post(PROBLEMS, payload, { idempotencyKey });
}
async function getAssessmentProblem(problemId) {
  return get(`${PROBLEMS}/${problemId}`);
}
async function importAssessmentProblems(payload, idempotencyKey) {
  return post(`${PROBLEMS}/import`, payload, { idempotencyKey });
}
async function getPracticeTestCases(problemId) {
  return get(`${PROBLEMS}/${problemId}/practice-test-cases`);
}
async function runPractice(problemId, payload, idempotencyKey) {
  return post(`${PROBLEMS}/${problemId}/practice-run`, payload, {
    idempotencyKey
  });
}
async function runTrial(problemId, payload) {
  return postWithoutIdempotency(`${PROBLEMS}/${problemId}/trial-run`, payload);
}
async function getAssessmentProblemTestCases(problemId) {
  return get(`${PROBLEMS}/${problemId}/test-cases`);
}
async function updateAssessmentProblem(problemId, payload) {
  return patch(`${PROBLEMS}/${problemId}`, payload);
}
async function retireAssessmentProblem(problemId, payload, idempotencyKey) {
  return post(`${PROBLEMS}/${problemId}/retire`, payload, { idempotencyKey });
}
async function deleteAssessmentProblem(problemId, payload, idempotencyKey) {
  return post(`${PROBLEMS}/${problemId}/delete`, payload, { idempotencyKey });
}
async function createAssessmentSubmission(assessmentId, payload, idempotencyKey) {
  return post(`${ASSESSMENTS}/${assessmentId}/submissions`, payload, {
    idempotencyKey
  });
}
async function listAssessmentSubmissions(query = {}) {
  return get(SUBMISSIONS, { params: query });
}
async function getAssessmentSubmissionCode(submissionId) {
  return get(
    `${SUBMISSIONS}/${submissionId}/code`
  );
}
async function getAssessmentSubmission(submissionId) {
  return get(`${SUBMISSIONS}/${submissionId}`);
}
async function listAssessmentReviews(submissionId) {
  return get(`${SUBMISSIONS}/${submissionId}/reviews`);
}
async function createAssessmentReview(submissionId, payload, idempotencyKey) {
  return post(`${SUBMISSIONS}/${submissionId}/reviews`, payload, {
    idempotencyKey
  });
}
async function listAssessmentResults(assessmentId, query = {}) {
  return get(`${ASSESSMENTS}/${assessmentId}/results`, {
    params: query
  });
}
async function listAssessmentMemberScores(assessmentId, query = {}) {
  return get(
    `${ASSESSMENTS}/${assessmentId}/member-scores`,
    { params: query }
  );
}
async function getSubmissionCode(submissionId) {
  return get(`${SUBMISSIONS}/${submissionId}/code`);
}
async function getSubmissionReport(submissionId) {
  return get(`${SUBMISSIONS}/${submissionId}/report`, { timeout: 6e4 });
}
/**
 * 题库练习的 AI 批改报告。
 *
 * 与提交报告同构（`source=PRACTICE`）：判题结论、失败用例快照与代码来自本人练习记录，
 * 推荐下一题在本人可见的公开题里挑；只读聚合，不写成绩。别人的练习记录后端返回 404。
 */
async function getPracticeReport(attemptId) {
  return get(`${PRACTICE_ATTEMPTS}/${attemptId}/report`, { timeout: 6e4 });
}
/** 单次练习记录详情（仅本人）：批改报告「重做本题」按练习记录 id 回填当时的语言与代码。 */
async function getPracticeAttempt(attemptId) {
  return get(`${PRACTICE_ATTEMPTS}/${attemptId}`);
}
async function askSubmissionTutor(submissionId, payload) {
  return postWithoutIdempotency(
    `${SUBMISSIONS}/${submissionId}/tutor`,
    payload
  );
}
async function publishAssessmentResults(assessmentId, payload, idempotencyKey) {
  return post(
    `${ASSESSMENTS}/${assessmentId}/publish-results`,
    payload,
    { idempotencyKey }
  );
}
async function listMistakeBook() {
  return get(MISTAKE_BOOK);
}
async function getMistakeCause(problemId) {
  return get(`${MISTAKE_BOOK}/${problemId}/cause`);
}
async function getMistakeLastCode(problemId) {
  return get(`${MISTAKE_BOOK}/${problemId}/last-code`);
}
export {
  AI_GENERATE_TIMEOUT_MS,
  askSubmissionTutor,
  cancelAiGeneration,
  closeAssessment,
  createAssessment,
  createAssessmentProblem,
  createAssessmentReview,
  createAssessmentSubmission,
  deleteAssessmentProblem,
  generateAiProblem,
  getAssessment,
  getAssessmentProblem,
  getAssessmentProblemTestCases,
  getAssessmentSubmission,
  getAssessmentSubmissionCode,
  getMistakeCause,
  getMistakeLastCode,
  getPracticeAttempt,
  getPracticeReport,
  getPracticeTestCases,
  getSubmissionCode,
  getSubmissionReport,
  importAssessmentProblems,
  listAssessmentMemberScores,
  listAssessmentProblems,
  listAssessmentResults,
  listAssessmentReviews,
  listAssessmentSubmissions,
  listAssessments,
  listMistakeBook,
  publishAssessment,
  publishAssessmentResults,
  retireAssessmentProblem,
  runPractice,
  runTrial,
  updateAssessment,
  updateAssessmentProblem
};
