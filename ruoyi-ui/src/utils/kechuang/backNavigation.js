function backActionFor(currentPath, historyBack, homeRouteName) {
  if (historyBack && historyBack !== currentPath) return { kind: "history" };
  return { kind: "route", name: homeRouteName };
}
function isSubpagePath(currentPath, homePath) {
  return currentPath !== homePath;
}
function reviewReturnAction(targetPath, historyBack) {
  return historyBack === targetPath ? "history" : "replace";
}
export {
  backActionFor,
  isSubpagePath,
  reviewReturnAction
};
