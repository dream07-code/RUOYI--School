import { API_PREFIX, get, patch, post, put } from "../client";
const QUIZ_QUESTIONS = `${API_PREFIX}/quiz-questions`;
const ASSESSMENTS = `${API_PREFIX}/assessments`;
async function listQuizQuestions(query = {}) {
  return get(QUIZ_QUESTIONS, { params: query });
}
async function createQuizQuestion(payload, idempotencyKey) {
  return post(QUIZ_QUESTIONS, payload, { idempotencyKey });
}
async function getQuizQuestion(questionId) {
  return get(`${QUIZ_QUESTIONS}/${questionId}`);
}
async function updateQuizQuestion(questionId, payload) {
  return patch(`${QUIZ_QUESTIONS}/${questionId}`, payload);
}
async function retireQuizQuestion(questionId, idempotencyKey) {
  return post(`${QUIZ_QUESTIONS}/${questionId}/retire`, {}, { idempotencyKey });
}
async function getAssessmentPaper(assessmentId) {
  return get(`${ASSESSMENTS}/${assessmentId}/paper`);
}
async function saveAnswerDraft(assessmentId, answers) {
  return put(`${ASSESSMENTS}/${assessmentId}/answer-sheet`, { answers });
}
async function submitAnswerSheet(assessmentId, idempotencyKey) {
  return post(`${ASSESSMENTS}/${assessmentId}/answer-sheet/submit`, {}, {
    idempotencyKey
  });
}
async function getMyAnswerSheet(assessmentId) {
  return get(`${ASSESSMENTS}/${assessmentId}/my-answer-sheet`);
}
async function listAnswerSheets(assessmentId, query = {}) {
  return get(`${ASSESSMENTS}/${assessmentId}/answer-sheets`, {
    params: query
  });
}
async function listQuizReview(assessmentId, query) {
  return get(`${ASSESSMENTS}/${assessmentId}/quiz-review`, {
    params: query
  });
}
async function getQuizReviewSummary(assessmentId) {
  return get(`${ASSESSMENTS}/${assessmentId}/quiz-review/summary`);
}
async function saveQuizReviewScores(assessmentId, payload, idempotencyKey) {
  return post(`${ASSESSMENTS}/${assessmentId}/quiz-review/scores`, payload, {
    idempotencyKey
  });
}
async function revokeQuizReviewScore(assessmentId, sheetId, position, version, idempotencyKey) {
  return post(
    `${ASSESSMENTS}/${assessmentId}/quiz-review/scores/${sheetId}/${position}/revoke`,
    { version },
    { idempotencyKey }
  );
}
export {
  createQuizQuestion,
  getAssessmentPaper,
  getMyAnswerSheet,
  getQuizQuestion,
  getQuizReviewSummary,
  listAnswerSheets,
  listQuizQuestions,
  listQuizReview,
  retireQuizQuestion,
  revokeQuizReviewScore,
  saveAnswerDraft,
  saveQuizReviewScores,
  submitAnswerSheet,
  updateQuizQuestion
};
