import { API_PREFIX, get, post } from "../client";
const BASE = `${API_PREFIX}/announcements`;
async function listAnnouncements() {
  return get(BASE);
}
async function createAnnouncement(payload, idempotencyKey) {
  return post(BASE, payload, { idempotencyKey });
}
async function withdrawAnnouncement(announcementId, idempotencyKey) {
  return post(`${BASE}/${announcementId}/withdraw`, {}, { idempotencyKey });
}
export {
  createAnnouncement,
  listAnnouncements,
  withdrawAnnouncement
};
