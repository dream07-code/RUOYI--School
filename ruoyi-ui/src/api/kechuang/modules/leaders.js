import { API_PREFIX, get, patch, post } from "../client";
const BASE = `${API_PREFIX}/direction-leaders`;
async function listLeaders(params = {}) {
  return get(BASE, { params });
}
async function appointLeader(payload, idempotencyKey) {
  return post(BASE, payload, { idempotencyKey });
}
async function updateLeader(memberId, payload) {
  return patch(`${BASE}/${memberId}`, payload);
}
async function revokeLeader(memberId, payload, idempotencyKey) {
  return post(`${BASE}/${memberId}/revoke`, payload, { idempotencyKey });
}
export {
  appointLeader,
  listLeaders,
  revokeLeader,
  updateLeader
};
