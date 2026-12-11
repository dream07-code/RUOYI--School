import { API_PREFIX, get } from "../client";
const BASE = `${API_PREFIX}/dashboard`;
async function getAdminDashboard(range = "30d") {
  return get(`${BASE}/admin`, { params: { range } });
}
async function getLeaderDashboard(range = "7d") {
  return get(`${BASE}/leader`, { params: { range } });
}
async function getStudentDashboard(range = "7d") {
  return get(`${BASE}/student`, { params: { range } });
}
export {
  getAdminDashboard,
  getLeaderDashboard,
  getStudentDashboard
};
