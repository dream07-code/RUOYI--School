import { API_PREFIX, get } from "../client";
async function listDirections() {
  return get(`${API_PREFIX}/directions`);
}
export {
  listDirections
};
