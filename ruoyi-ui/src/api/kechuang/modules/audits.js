import { API_PREFIX, get } from "../client";
async function listAudits(params = {}) {
  return get(`${API_PREFIX}/audits`, { params });
}
export {
  listAudits
};
