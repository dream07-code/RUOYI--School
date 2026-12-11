function resolveDashboardComponent(role) {
  if (role === "COLLEGE_ADMIN") return "AdminDashboardView";
  if (role === "DIRECTION_LEADER") return "LeaderDashboardView";
  if (role === "STUDENT") return "StudentDashboardView";
  return null;
}
export {
  resolveDashboardComponent
};
