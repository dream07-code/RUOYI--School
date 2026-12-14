const KNOWN_CODES = /* @__PURE__ */ new Set([
  "INVALID_REQUEST",
  "OLD_PASSWORD_INVALID",
  "PASSWORD_POLICY_VIOLATION",
  "UNAUTHORIZED",
  "TOKEN_EXPIRED",
  "INVALID_CREDENTIALS",
  "REFRESH_TOKEN_INVALID",
  "FORBIDDEN",
  "IDENTITY_NOT_PROVISIONED",
  "PASSWORD_CHANGE_REQUIRED",
  "ACCOUNT_DISABLED",
  "MEMBER_REMOVED",
  "NOT_FOUND",
  "METHOD_NOT_ALLOWED",
  "VERSION_CONFLICT",
  "ACCOUNT_ALREADY_EXISTS",
  "REPORT_ALREADY_EXISTS",
  "REPORT_NOT_EDITABLE",
  "INVALID_STATE",
  "ASSESSMENT_CLOSED",
  "IDEMPOTENCY_CONFLICT",
  "MONTH_CLOSED",
  "SCORING_PENDING",
  "RATE_LIMITED",
  "INTERNAL_ERROR",
  "RULES_NOT_CONFIGURED",
  "SERVICE_UNAVAILABLE"
]);
class ApiError extends Error {
  /** 业务错误码；后端未返回时为本地码。 */
  code;
  /** HTTP 状态码；网络层失败时为 0。 */
  httpStatus;
  /** 429 时来自 Retry-After 响应头的建议退避秒数。 */
  retryAfterSeconds;
  /** 后端返回的完整错误体，便于排查。 */
  body;
  constructor(init) {
    super(init.message);
    this.name = "ApiError";
    this.code = init.code;
    this.httpStatus = init.httpStatus;
    this.retryAfterSeconds = init.retryAfterSeconds ?? null;
    this.body = init.body;
  }
  // -- 认证相关 --------------------------------------------------------------
  /**
   * access token 失效。应触发 single-flight 刷新并重放原请求一次；
   * 刷新失败则清空状态回登录页，绝不循环刷新。
   */
  get isTokenExpired() {
    return this.code === "TOKEN_EXPIRED" || this.code === "UNAUTHORIZED";
  }
  /** refresh token 失效。不能重试，必须重新登录。 */
  get isRefreshInvalid() {
    return this.code === "REFRESH_TOKEN_INVALID";
  }
  /** 登录凭据错误。契约要求账号不存在/密码错/账号被禁用统一返回此码，避免枚举学号。 */
  get isInvalidCredentials() {
    return this.code === "INVALID_CREDENTIALS";
  }
  /**
   * 受限改密会话访问业务接口。后端强制执行；前端路由守卫只是 UX。
   * 收到此码应切到改密页，不重试。
   */
  get isPasswordChangeRequired() {
    return this.code === "PASSWORD_CHANGE_REQUIRED";
  }
  /** 账号被停用，阻断使用，不重试。 */
  get isAccountDisabled() {
    return this.code === "ACCOUNT_DISABLED";
  }
  /** 成员已被移出，撤销在籍权限。是否允许只读登录属待确认事项。 */
  get isMemberRemoved() {
    return this.code === "MEMBER_REMOVED";
  }
  /** 权限不足。不重试。 */
  get isForbidden() {
    return this.code === "FORBIDDEN";
  }
  // -- 状态与并发 ------------------------------------------------------------
  /**
   * 乐观锁冲突。必须重新获取详情后由用户重新提交，不能盲目重试覆盖。
   * 同样适用于幂等键冲突（同 key 不同请求体）。
   */
  get isVersionConflict() {
    return this.code === "VERSION_CONFLICT";
  }
  /** 幂等键冲突：同 key 但请求体不同。属于客户端 bug，不应自动重试。 */
  get isIdempotencyConflict() {
    return this.code === "IDEMPOTENCY_CONFLICT";
  }
  /** 资源已存在（重复学号、重复周期报告等）。 */
  get isAlreadyExists() {
    return this.code === "ACCOUNT_ALREADY_EXISTS" || this.code === "REPORT_ALREADY_EXISTS";
  }
  // -- 限流与不可用 ----------------------------------------------------------
  /** 触发限流，应按 retryAfterSeconds 退避。 */
  get isRateLimited() {
    return this.code === "RATE_LIMITED";
  }
  /**
   * 规则未配置齐（如月度评定参数缺失）。这是一等 UI 状态：
   * 应禁用相关执行按钮并提示，不是普通错误提示。
   */
  get isRulesNotConfigured() {
    return this.code === "RULES_NOT_CONFIGURED";
  }
  /** 评分未结清。不得按保底分继续执行淘汰或重复累计积分。 */
  get isScoringPending() {
    return this.code === "SCORING_PENDING";
  }
  get isServiceUnavailable() {
    return this.code === "SERVICE_UNAVAILABLE";
  }
  // -- 分类 ----------------------------------------------------------------
  /** 网络层失败（无响应），可安全重试。 */
  get isNetworkError() {
    return this.code === "NETWORK_ERROR";
  }
  /** 该错误是否适合自动重试。 */
  get isRetryable() {
    return this.code === "NETWORK_ERROR" || this.code === "SERVICE_UNAVAILABLE" || this.isRateLimited;
  }
}
function parseRetryAfter(header) {
  if (typeof header !== "string") return null;
  const seconds = Number.parseInt(header.trim(), 10);
  return Number.isFinite(seconds) && seconds >= 0 ? seconds : null;
}
function isRecord(value) {
  return typeof value === "object" && value !== null;
}
function toApiError(error) {
  if (error instanceof ApiError) return error;
  const response = isRecord(error) && isRecord(error.response) ? error.response : null;
  if (!response) {
    const message = isRecord(error) && typeof error.message === "string" && error.message ? error.message : "\u7F51\u7EDC\u8BF7\u6C42\u5931\u8D25";
    return new ApiError({ code: "NETWORK_ERROR", httpStatus: 0, message, body: error });
  }
  const httpStatus = typeof response.status === "number" ? response.status : 0;
  const rawBody = response.data;
  const headers = response.headers;
  const retryAfterSeconds = isRecord(headers) ? parseRetryAfter(headers["retry-after"]) : null;
  if (isRecord(rawBody) && typeof rawBody.code === "string") {
    const code = KNOWN_CODES.has(rawBody.code) ? rawBody.code : "UNEXPECTED_RESPONSE";
    const message = typeof rawBody.message === "string" && rawBody.message ? rawBody.message : "\u8BF7\u6C42\u5931\u8D25";
    return new ApiError({
      code,
      httpStatus,
      message,
      retryAfterSeconds,
      body: rawBody
    });
  }
  return new ApiError({
    code: "UNEXPECTED_RESPONSE",
    httpStatus,
    message: `\u670D\u52A1\u8FD4\u56DE\u4E86\u975E\u9884\u671F\u54CD\u5E94\uFF08HTTP ${httpStatus}\uFF09`,
    retryAfterSeconds,
    body: rawBody
  });
}
function describeError(error) {
  switch (error.code) {
    case "NETWORK_ERROR":
      return "\u65E0\u6CD5\u8FDE\u63A5\u670D\u52A1\u5668\uFF0C\u8BF7\u68C0\u67E5\u7F51\u7EDC\u540E\u91CD\u8BD5";
    case "UNEXPECTED_RESPONSE":
      return "\u670D\u52A1\u8FD4\u56DE\u5F02\u5E38\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5";
    case "INVALID_CREDENTIALS":
      return "\u8D26\u53F7\u6216\u5BC6\u7801\u9519\u8BEF";
    case "OLD_PASSWORD_INVALID":
      return "\u5F53\u524D\u5BC6\u7801\u4E0D\u6B63\u786E";
    case "PASSWORD_POLICY_VIOLATION":
      return "\u65B0\u5BC6\u7801\u4E0D\u7B26\u5408\u8981\u6C42\uFF1A12\u201364 \u4E2A\u5B57\u7B26\uFF0C\u4E0D\u80FD\u5305\u542B\u5168\u7A7A\u767D\uFF0C\u4E14\u4E0D\u80FD\u4E0E\u5F53\u524D\u5BC6\u7801\u76F8\u540C";
    case "TOKEN_EXPIRED":
    case "UNAUTHORIZED":
      return "\u767B\u5F55\u72B6\u6001\u5DF2\u5931\u6548\uFF0C\u8BF7\u91CD\u65B0\u767B\u5F55";
    case "REFRESH_TOKEN_INVALID":
      return "\u767B\u5F55\u5DF2\u8FC7\u671F\uFF0C\u8BF7\u91CD\u65B0\u767B\u5F55";
    case "PASSWORD_CHANGE_REQUIRED":
      return "\u8BF7\u5148\u4FEE\u6539\u521D\u59CB\u5BC6\u7801\u540E\u518D\u7EE7\u7EED\u4F7F\u7528";
    case "ACCOUNT_DISABLED":
      return "\u8D26\u53F7\u5DF2\u88AB\u505C\u7528\uFF0C\u8BF7\u8054\u7CFB\u5B66\u9662\u7BA1\u7406\u5458";
    case "MEMBER_REMOVED":
      return "\u8BE5\u6210\u5458\u5DF2\u4E0D\u5728\u7C4D\uFF0C\u65E0\u6CD5\u7EE7\u7EED\u4F7F\u7528";
    case "FORBIDDEN":
      return "\u6CA1\u6709\u6743\u9650\u6267\u884C\u8BE5\u64CD\u4F5C";
    case "IDENTITY_NOT_PROVISIONED":
      return "\u5F53\u524D\u8D26\u53F7\u5C1A\u672A\u5EFA\u7ACB\u79D1\u521B\u6210\u5458\u6863\u6848\uFF1A\u8BF7\u5728\u300C\u79D1\u521B\u4E2D\u67A2 \u2192 \u6210\u5458\u7BA1\u7406\u300D\u7528\u540C\u4E00\u5B66\u53F7\u6DFB\u52A0\u6210\u5458\u540E\u91CD\u8BD5";
    case "VERSION_CONFLICT":
      return "\u6570\u636E\u5DF2\u88AB\u4ED6\u4EBA\u4FEE\u6539\uFF0C\u8BF7\u5237\u65B0\u540E\u91CD\u8BD5";
    case "IDEMPOTENCY_CONFLICT":
      return "\u91CD\u590D\u63D0\u4EA4\u4E86\u4E0D\u540C\u7684\u5185\u5BB9\uFF0C\u8BF7\u5237\u65B0\u540E\u91CD\u8BD5";
    case "ACCOUNT_ALREADY_EXISTS":
      return "\u8BE5\u5B66\u53F7\u5DF2\u5B58\u5728";
    case "REPORT_ALREADY_EXISTS":
      return "\u8BE5\u5468\u671F\u7684\u62A5\u544A\u5DF2\u5B58\u5728";
    case "REPORT_NOT_EDITABLE":
      return "\u8BE5\u62A5\u544A\u5F53\u524D\u4E0D\u53EF\u4FEE\u6539";
    case "INVALID_STATE":
      return "\u5F53\u524D\u72B6\u6001\u4E0D\u5141\u8BB8\u8BE5\u64CD\u4F5C";
    case "ASSESSMENT_CLOSED":
      return "\u8BE5\u8003\u6838\u5DF2\u5173\u95ED\uFF0C\u4E0D\u80FD\u518D\u63D0\u4EA4\u4EE3\u7801\uFF1B\u5982\u9700\u8865\u4EA4\u8BF7\u8054\u7CFB\u8001\u5E08";
    case "MONTH_CLOSED":
      return "\u8BE5\u6708\u4EFD\u5DF2\u7ED3\u7B97\uFF0C\u9700\u7BA1\u7406\u5458\u91CD\u65B0\u5F00\u542F";
    case "SCORING_PENDING":
      return "\u5B58\u5728\u5F85\u5904\u7406\u7684\u8BC4\u5206\u6216\u590D\u6838\uFF0C\u6682\u4E0D\u80FD\u6267\u884C";
    case "RULES_NOT_CONFIGURED":
      return "\u76F8\u5173\u89C4\u5219\u5C1A\u672A\u914D\u7F6E\u5B8C\u6210\uFF0C\u6682\u4E0D\u80FD\u6267\u884C";
    case "PROBLEM_IN_USE":
      return "\u8BE5\u9898\u76EE\u5DF2\u88AB\u8003\u6838\u5F15\u7528\u6216\u5DF2\u6709\u63D0\u4EA4\u8BB0\u5F55\uFF0C\u65E0\u6CD5\u5220\u9664\uFF1B\u53EF\u6539\u4E3A\u9000\u5F79";
    case "MEMBER_IN_USE":
      return "\u8BE5\u5B66\u751F\u5DF2\u6709\u65E5\u62A5\u3001\u79EF\u5206\u6216\u8003\u6838\u8BB0\u5F55\uFF0C\u65E0\u6CD5\u5220\u9664\uFF1B\u5386\u53F2\u8BB0\u5F55\u9700\u4FDD\u7559";
    case "RATE_LIMITED":
      return error.retryAfterSeconds ? `\u64CD\u4F5C\u8FC7\u4E8E\u9891\u7E41\uFF0C\u8BF7 ${error.retryAfterSeconds} \u79D2\u540E\u91CD\u8BD5` : "\u64CD\u4F5C\u8FC7\u4E8E\u9891\u7E41\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5";
    case "NOT_FOUND":
      return "\u8BF7\u6C42\u7684\u8D44\u6E90\u4E0D\u5B58\u5728";
    case "METHOD_NOT_ALLOWED":
      return "\u8BF7\u6C42\u65B9\u5F0F\u4E0D\u6B63\u786E";
    case "INVALID_REQUEST": {
      const detail = (error.message ?? "").replace(/^Invalid request:\s*/, "").trim();
      return detail && detail !== "Invalid request" ? `\u8BF7\u6C42\u5185\u5BB9\u4E0D\u5408\u6CD5\uFF1A${detail}` : "\u8BF7\u6C42\u5185\u5BB9\u4E0D\u5408\u6CD5";
    }
    case "SERVICE_UNAVAILABLE":
      return "\u670D\u52A1\u6682\u65F6\u4E0D\u53EF\u7528\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5";
    case "INTERNAL_ERROR":
      return "\u670D\u52A1\u5668\u5185\u90E8\u9519\u8BEF\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5";
    default:
      return error.message || "\u8BF7\u6C42\u5931\u8D25";
  }
}
export {
  ApiError,
  describeError,
  toApiError
};
