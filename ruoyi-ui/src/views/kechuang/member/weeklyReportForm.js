function parseIsoDate(value) {
  const matched = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value.trim());
  if (!matched) return null;
  const [, year, month, day] = matched;
  const date = new Date(Date.UTC(Number(year), Number(month) - 1, Number(day)));
  if (date.getUTCMonth() !== Number(month) - 1 || date.getUTCDate() !== Number(day)) return null;
  return date;
}
function isWeekStart(value) {
  const date = parseIsoDate(value);
  return date !== null && date.getUTCDay() === 1;
}
function parseLinkLines(text) {
  const links = [];
  const invalidLines = [];
  text.split("\n").forEach((raw, index) => {
    const line = raw.trim();
    if (!line) return;
    if (isHttpUrl(line)) links.push(line);
    else invalidLines.push(index + 1);
  });
  return { links, invalidLines, tooMany: links.length > 10 };
}
function isHttpUrl(value) {
  try {
    const url = new URL(value);
    return url.protocol === "http:" || url.protocol === "https:";
  } catch {
    return false;
  }
}
export {
  isHttpUrl,
  isWeekStart,
  parseLinkLines
};
