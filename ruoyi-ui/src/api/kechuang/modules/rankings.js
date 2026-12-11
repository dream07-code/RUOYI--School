import { API_PREFIX, get } from "../client";
const BASE = `${API_PREFIX}/rankings`;
async function getOverallRanking(params = {}) {
  return get(`${BASE}/overall`, { params });
}
async function getDirectionRanking(directionId, params = {}) {
  return get(`${BASE}/directions/${directionId}`, { params });
}
async function getMyRanking(params = {}) {
  return get(`${BASE}/me`, { params });
}
export {
  getDirectionRanking,
  getMyRanking,
  getOverallRanking
};
