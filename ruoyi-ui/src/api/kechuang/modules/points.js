import { API_PREFIX, get } from "../client";
const BASE = `${API_PREFIX}/points`;
async function getMyPoints(month) {
  return get(`${BASE}/me`, { params: month ? { month } : {} });
}
async function listPointEntries(params = {}) {
  return get(`${BASE}/ledger`, { params });
}
async function collectPointEntries(memberIds, filters, page, size, fetchPage = listPointEntries) {
  const uniqueMemberIds = [...new Set(memberIds.filter(Boolean))];
  const allItems = [];
  for (const memberId of uniqueMemberIds) {
    let currentPage = 1;
    let received = 0;
    let total = 0;
    do {
      const result = await fetchPage({
        memberId,
        page: currentPage,
        size: 200,
        month: filters.month
      });
      allItems.push(...result.items);
      received += result.items.length;
      total = result.total;
      currentPage += 1;
    } while (received < total && received > 0);
  }
  allItems.sort((a, b) => {
    const byTime = b.recordedAt.localeCompare(a.recordedAt);
    if (byTime !== 0) return byTime;
    const aId = BigInt(a.id);
    const bId = BigInt(b.id);
    return aId === bId ? 0 : aId > bId ? -1 : 1;
  });
  const start = Math.max(0, (page - 1) * size);
  return {
    items: allItems.slice(start, start + size),
    page,
    size,
    total: allItems.length
  };
}
export {
  collectPointEntries,
  getMyPoints,
  listPointEntries
};
