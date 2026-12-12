<script setup lang="ts">
import { computed, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ApartmentOutlined,
  AuditOutlined,
  BankOutlined,
  DownOutlined,
  FieldTimeOutlined,
  FileTextOutlined,
  HomeOutlined,
  LogoutOutlined,
  MenuOutlined,
  SolutionOutlined,
  TeamOutlined,
  TrophyOutlined,
  UserOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'
import {
  Button,
  Drawer,
  Grid,
  Layout,
  LayoutContent,
  LayoutHeader,
  LayoutSider,
  Menu,
  MenuItem,
} from 'ant-design-vue'

import { usePermissionStore } from '@/store/modules/permission'
import { useUserStore } from '@/store/modules/user'
import { roleLabel } from '@/utils/role'

interface NavItem {
  /** 与路由 name 一致，便于按 key 跳转与高亮 */
  key: string
  label: string
  icon: Component
}

const ICON_MAP: Record<string, Component> = {
  home: HomeOutlined,
  'file-text': FileTextOutlined,
  audit: AuditOutlined,
  warning: WarningOutlined,
  trophy: TrophyOutlined,
  bank: BankOutlined,
  apartment: ApartmentOutlined,
  team: TeamOutlined,
  solution: SolutionOutlined,
  'field-time': FieldTimeOutlined,
}

const auth = useUserStore()
const permissionStore = usePermissionStore()
const route = useRoute()
const router = useRouter()

const roleName = computed(() => roleLabel(auth.role))

/**
 * 侧栏菜单由后端若依 /getRouters 动态下发（来自 sys_menu / sys_role_menu），
 * 视觉与布局与原版保持 100% 一致。
 */
const navItems = computed<NavItem[]>(() =>
  permissionStore.sidebarRoutes.map((item) => ({
    key: item.name,
    label: item.meta?.title ?? item.name,
    icon: ICON_MAP[item.meta?.icon ?? ''] ?? FileTextOutlined,
  })),
)

/** 只有一项导航时侧栏没有意义（首页除外） */
const showNav = computed(() => navItems.value.length > 1)

const screens = Grid.useBreakpoint()
// 被若依以 iframe（内链）嵌入时可视宽度约 900px，低于 AntD 的 lg(992) 会被判成移动端、
// 侧栏收进抽屉，表现为"只有内容没有菜单"。这里把断点降到 md(768)，嵌入式场景仍按桌面布局渲染。
const isMobile = computed(() => screens.value.md === false)
const drawerOpen = ref(false)

/** 新建/修改申报是「我的申报」的子页面，归到同一菜单项保持高亮 */
const MENU_ALIAS: Record<string, string> = {
  'my-application-new': 'my-applications',
  'my-application-edit': 'my-applications',
}

const selectedKeys = computed<string[]>(() => {
  const name = typeof route.name === 'string' ? route.name : ''
  return name ? [MENU_ALIAS[name] ?? name] : []
})

function onMenuClick({ key }: { key: string | number }): void {
  drawerOpen.value = false
  if (key !== route.name) {
    router.push({ name: String(key) })
  }
}

async function onLogout(): Promise<void> {
  await auth.logout()
  permissionStore.reset()
  router.replace({ name: 'login' })
}

function onChangePassword(): void {
  router.push({ name: 'change-password' })
}
</script>

<template>
  <Layout class="app-layout">
    <LayoutHeader class="app-header">
      <div class="app-header__lead">
        <Button
          v-if="showNav && isMobile"
          type="text"
          class="app-header__menu"
          aria-label="打开导航"
          @click="drawerOpen = true"
        >
          <template #icon><MenuOutlined /></template>
        </Button>
        <div class="app-header__title">创新创业工程学分申报审核系统</div>
      </div>

      <div class="app-header__user">
        <a-dropdown placement="bottomRight">
          <span class="app-header__user-trigger">
            <UserOutlined />
            <span class="app-header__user-name">{{ auth.displayName }}</span>
            <a-tag color="blue" class="app-header__role">{{ roleName }}</a-tag>
            <DownOutlined />
          </span>
          <template #overlay>
            <Menu>
              <MenuItem key="password" @click="onChangePassword">修改密码</MenuItem>
              <MenuItem key="logout" @click="onLogout">
                <LogoutOutlined />
                <span>退出登录</span>
              </MenuItem>
            </Menu>
          </template>
        </a-dropdown>
      </div>
    </LayoutHeader>

    <Layout class="app-body">
      <LayoutSider
        v-if="showNav"
        class="app-sider"
        :width="200"
        breakpoint="lg"
        collapsed-width="0"
        :trigger="null"
        theme="light"
      >
        <Menu :selected-keys="selectedKeys" mode="inline" @click="onMenuClick">
          <MenuItem v-for="item in navItems" :key="item.key">
            <template #icon><component :is="item.icon" /></template>
            {{ item.label }}
          </MenuItem>
        </Menu>
      </LayoutSider>

      <LayoutContent class="app-content">
        <RouterView />
      </LayoutContent>
    </Layout>

    <Drawer
      v-if="showNav"
      v-model:open="drawerOpen"
      class="app-drawer"
      placement="left"
      :width="240"
      :closable="false"
      title="导航"
      :body-style="{ padding: 0 }"
    >
      <Menu :selected-keys="selectedKeys" mode="inline" @click="onMenuClick">
        <MenuItem v-for="item in navItems" :key="item.key">
          <template #icon><component :is="item.icon" /></template>
          {{ item.label }}
        </MenuItem>
      </Menu>
    </Drawer>
  </Layout>
</template>

<style scoped>
.app-layout {
  min-height: 100%;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 16px;
  background: #001529;
}

.app-header__lead {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.app-header__menu {
  flex: none;
  color: rgba(255, 255, 255, 0.85);
}

.app-header__title {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.app-header__user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.85);
  cursor: pointer;
}

.app-header__role {
  margin: 0;
}

.app-body {
  min-height: calc(100vh - 64px);
}

.app-sider {
  border-right: 1px solid #f0f0f0;
}

.app-content {
  min-height: calc(100vh - 64px);
}

@media (max-width: 576px) {
  .app-header__title {
    font-size: 14px;
  }

  .app-header__user-name {
    display: none;
  }
}
</style>
