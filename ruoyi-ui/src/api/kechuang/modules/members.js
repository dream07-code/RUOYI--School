import { API_PREFIX, get, patch, post, postWithoutIdempotency } from "../client";
const BASE = `${API_PREFIX}/members`;
async function listMembers(params = {}) {
  return get(BASE, { params });
}
async function createMember(payload, idempotencyKey) {
  return post(BASE, payload, { idempotencyKey });
}
async function getMember(memberId) {
  return get(`${BASE}/${memberId}`);
}
async function updateMember(memberId, payload) {
  return patch(`${BASE}/${memberId}`, payload);
}
async function correctStudentNumber(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/account-corrections`, payload, { idempotencyKey });
}
async function resetMemberPassword(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/password-reset`, payload, { idempotencyKey });
}
async function restoreMember(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/restore`, payload, { idempotencyKey });
}
async function addMemberPoints(memberId, payload) {
  return postWithoutIdempotency(`${BASE}/${memberId}/points`, payload);
}
async function resetMemberPoints(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/points/reset`, payload, { idempotencyKey });
}
async function deleteMember(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/delete`, payload, { idempotencyKey });
}
export {
  addMemberPoints,
  correctStudentNumber,
  createMember,
  deleteMember,
  getMember,
  listMembers,
  resetMemberPassword,
  resetMemberPoints,
  restoreMember,
  updateMember
};
