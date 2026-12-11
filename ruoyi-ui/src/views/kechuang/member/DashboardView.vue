<script setup>
import { computed } from "vue";
import AdminDashboardView from "@/views/kechuang/admin/AdminDashboardView.vue";
import LeaderDashboardView from "@/views/kechuang/leader/LeaderDashboardView.vue";
import StudentDashboardView from "@/views/kechuang/member/StudentDashboardView.vue";
import { resolveDashboardComponent } from "@/views/kechuang/dashboardRole";
import { useAuthStore } from "@/store/modules/kechuangAuth";
const auth = useAuthStore();
const components = {
  AdminDashboardView,
  LeaderDashboardView,
  StudentDashboardView
};
const dashboardComponent = computed(() => {
  const name = resolveDashboardComponent(auth.role);
  return name ? components[name] ?? null : null;
});
</script>

<template>
  <component :is="dashboardComponent" v-if="dashboardComponent" />
</template>
