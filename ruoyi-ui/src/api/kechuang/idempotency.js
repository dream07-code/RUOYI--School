function newIdempotencyKey() {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  if (typeof crypto !== "undefined" && typeof crypto.getRandomValues === "function") {
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = bytes[6] & 15 | 64;
    bytes[8] = bytes[8] & 63 | 128;
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
    return [
      hex.slice(0, 8),
      hex.slice(8, 12),
      hex.slice(12, 16),
      hex.slice(16, 20),
      hex.slice(20, 32)
    ].join("-");
  }
  throw new Error("\u5F53\u524D\u73AF\u5883\u4E0D\u652F\u6301\u751F\u6210 UUID\uFF0C\u65E0\u6CD5\u4FDD\u8BC1\u5199\u64CD\u4F5C\u7684\u5E42\u7B49\u6027");
}
class WriteOperation {
  key;
  /** 记录已发起的尝试次数，便于 UI 区分首次提交与重试。 */
  attempts = 0;
  constructor(key = newIdempotencyKey()) {
    this.key = key;
  }
  /** 取用一次尝试的 key（每次尝试都返回同一个值）。 */
  nextKey() {
    this.attempts += 1;
    return this.key;
  }
}
class FormSubmissionKey {
  key = null;
  fingerprint = null;
  /**
   * 取得本次提交应使用的 key。
   *
   * @param fingerprint 当前表单内容的指纹（例如 JSON.stringify 的稳定序列化结果）。
   *                    内容变化时自动换新 key。
   */
  keyFor(fingerprint) {
    if (this.key === null || this.fingerprint !== fingerprint) {
      this.key = newIdempotencyKey();
      this.fingerprint = fingerprint;
    }
    return this.key;
  }
  /** 提交成功后重置，使下一次提交使用新 key。 */
  reset() {
    this.key = null;
    this.fingerprint = null;
  }
}
export {
  FormSubmissionKey,
  WriteOperation,
  newIdempotencyKey
};
