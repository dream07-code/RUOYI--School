import { API_PREFIX, get, patch, post, postWithoutIdempotency } from "../client";
const DAILY = `${API_PREFIX}/daily-reports`;
async function listDailyReports(params = {}) {
  return get(DAILY, { params });
}
async function createDailyReport(payload, idempotencyKey) {
  return post(DAILY, payload, { idempotencyKey });
}
async function getDailyReport(reportId) {
  return get(`${DAILY}/${reportId}`);
}
async function updateDailyReport(reportId, payload) {
  return patch(`${DAILY}/${reportId}`, payload);
}
async function submitDailyReport(reportId, version, idempotencyKey) {
  return post(`${DAILY}/${reportId}/submit`, { version }, { idempotencyKey });
}
async function scoreDailyReport(reportId, payload) {
  return postWithoutIdempotency(`${DAILY}/${reportId}/score`, payload);
}
const WEEKLY = `${API_PREFIX}/weekly-reports`;
async function listWeeklyReports(params = {}) {
  return get(WEEKLY, { params });
}
async function createWeeklyReport(payload, idempotencyKey) {
  return post(WEEKLY, payload, { idempotencyKey });
}
async function getWeeklyReport(reportId) {
  return get(`${WEEKLY}/${reportId}`);
}
async function updateWeeklyReport(reportId, payload) {
  return patch(`${WEEKLY}/${reportId}`, payload);
}
async function submitWeeklyReport(reportId, version, idempotencyKey) {
  return post(`${WEEKLY}/${reportId}/submit`, { version }, { idempotencyKey });
}
async function scoreWeeklyReport(reportId, payload) {
  return postWithoutIdempotency(`${WEEKLY}/${reportId}/score`, payload);
}
async function uploadReportImage(file) {
  const form = new FormData();
  form.append("file", file);
  return postWithoutIdempotency(`${API_PREFIX}/report-images`, form, {
    headers: { "Content-Type": "multipart/form-data" },
    // 大图在慢网下可能超过默认 15s，单独放宽。
    timeout: 12e4
  });
}
export {
  createDailyReport,
  createWeeklyReport,
  getDailyReport,
  getWeeklyReport,
  listDailyReports,
  listWeeklyReports,
  scoreDailyReport,
  scoreWeeklyReport,
  submitDailyReport,
  submitWeeklyReport,
  updateDailyReport,
  updateWeeklyReport,
  uploadReportImage
};
