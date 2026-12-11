import { API_PREFIX, get, patch, post, postWithoutIdempotency } from "../client";
const BASE = `${API_PREFIX}/tutor`;
const TUTOR_CHAT_TIMEOUT_MS = 18e4;
async function askTutorChat(payload) {
  return postWithoutIdempotency(`${BASE}/chat`, payload, {
    timeout: TUTOR_CHAT_TIMEOUT_MS
  });
}
async function listTutorConversations(page = 1, size = 20) {
  return get(`${BASE}/conversations`, { params: { page, size } });
}
async function createTutorConversation(payload, idempotencyKey) {
  return post(`${BASE}/conversations`, payload, { idempotencyKey });
}
async function getTutorConversationMessages(conversationId) {
  return get(`${BASE}/conversations/${conversationId}/messages`);
}
async function renameTutorConversation(conversationId, title) {
  return patch(`${BASE}/conversations/${conversationId}`, { title });
}
async function deleteTutorConversation(conversationId, idempotencyKey) {
  return post(
    `${BASE}/conversations/${conversationId}/delete`,
    {},
    { idempotencyKey }
  );
}
async function getTutorLearningProfile() {
  return get(`${BASE}/profile`);
}
export {
  TUTOR_CHAT_TIMEOUT_MS,
  askTutorChat,
  createTutorConversation,
  deleteTutorConversation,
  getTutorConversationMessages,
  getTutorLearningProfile,
  listTutorConversations,
  renameTutorConversation
};
