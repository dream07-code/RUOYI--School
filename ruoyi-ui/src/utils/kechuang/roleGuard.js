import { ElMessage } from "element-plus";
import { useAuthStore } from "@/store/modules/kechuangAuth";
import { describeError, toApiError } from "@/api/kechuang/errors";

/**
 * 页面级角色守卫：与后端各 ScopePolicy 保持同一口径。
 *
 * <p>用法（onMounted 里先判定，不通过就不发请求，避免 403 弹窗 + 空页面）：
 * <pre>
 * onMounted(async () => {
 *   if (!(await requireRoles(["STUDENT"], router, "错题本仅学生账号可用"))) return;
 *   void load();
 * });
 * </pre>
 *
 * @param {string[]} roles 允许访问的科创业务角色（STUDENT / DIRECTION_LEADER / COLLEGE_ADMIN）
 * @param {import('vue-router').Router} router
 * @param {string} [message] 不满足时的提示文案
 * @returns {Promise<boolean>} 是否放行
 */
export async function requireRoles(roles, router, message) {
  const auth = useAuthStore();
  await auth.ensureLoaded();
  if (roles.includes(auth.role)) return true;
  // 身份拉取本身失败（典型：账号只有若依身份、没建科创成员档案）时，直接透出后端给的
  // 可执行提示。否则会提示成"仅学生账号可用"，把人往"权限配错了"的错误方向引。
  if (!auth.role && auth.loadError) {
    ElMessage.error(describeError(toApiError(auth.loadError)));
  } else {
    ElMessage.warning(message || "当前账号无权访问该功能");
  }
  router.replace({ name: auth.homeRouteName });
  return false;
}
