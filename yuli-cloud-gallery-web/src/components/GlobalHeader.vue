<template>
  <div id="globalHeader">
    <a-row :wrap="false">
      <a-col flex="200px">
        <router-link to="/" class="brand-link" aria-label="郁离云图库首页">
          <picture>
            <source media="(max-width: 480px)" :srcset="brandingBase + 'logo-symbol.png'" />
            <img class="logo" :src="brandingBase + 'logo.png'" alt="郁离云图库" />
          </picture>
        </router-link>
      </a-col>
      <a-col flex="auto">
        <a-menu
          :selectedKeys="[route.path]"
          mode="horizontal"
          @click="onMenuClick"
          :items="items"
        />
        <a v-if="CLOUD_DRIVE_URL" class="cloud-drive-link" :href="CLOUD_DRIVE_URL" target="_blank" rel="noopener">
          云梦空间 <ExportOutlined aria-hidden="true" />
        </a>
      </a-col>
      <!--修改后的用户登录状态区域-->
      <a-col flex="120px">
        <div class="user-login-status">
          <div v-if="loginUser.id">
            <a-dropdown>
              <a-space>
                <a-avatar :src="loginUser.userAvatar" />
                {{ loginUser.userName ?? '无名' }}
              </a-space>
              <template #overlay>
                <a-menu>
                  <a-menu-item @click="goToProfile">
                    <UserOutlined />
                    个人中心
                  </a-menu-item>
                  <a-menu-divider />
                  <a-menu-item @click="doLogout">
                    <LogoutOutlined />
                    退出登录
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
          </div>
          <div v-else>
            <a-button type="primary" href="/user/login">登录</a-button>
          </div>
        </div>
      </a-col>
    </a-row>
  </div>
</template>
<script lang="ts" setup>
import { computed, h } from 'vue'
import { storeToRefs } from 'pinia'
import { ExportOutlined, HomeOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons-vue'
import { type MenuProps, message } from 'ant-design-vue'
import { useRoute, useRouter } from 'vue-router'
import { useLonginUserStore } from '@/stores/useLonginUserStore.ts'
import { logout } from '@/services/api/userController.ts'
import checkAccess from '@/access/checkAccess'
import ACCESS_ENUM from '@/access/accessEnum'
import type { ACCESS_TYPE } from '@/access/accessEnum'
import { CLOUD_DRIVE_URL } from '@/constants/links'

const brandingBase = `${import.meta.env.BASE_URL}branding/`
const loginUserStore = useLonginUserStore()
// 使用 storeToRefs 保持响应性
const { loginUser } = storeToRefs(loginUserStore)

// 菜单列表（包含权限配置）
interface MenuItemWithAccess {
  key: string
  icon?: () => ReturnType<typeof h>
  label: string | ReturnType<typeof h>
  title?: string
  access?: ACCESS_TYPE
}

const originItems: MenuItemWithAccess[] = [
  {
    key: '/',
    icon: () => h(HomeOutlined),
    label: '主页',
    title: '主页',
    access: ACCESS_ENUM.NOT_LOGIN,
  },
  {
    key: '/admin/userManage',
    label: '用户管理',
    title: '用户管理',
    access: ACCESS_ENUM.ADMIN,
  },
  {
    key: '/add_picture',
    label:'创建图片',
    title:'创建图片',
    access:ACCESS_ENUM.USER
  },
  {
    key: '/admin/pictureManage',
    label: '图片管理',
    title: '图片管理',
    access:ACCESS_ENUM.ADMIN
  },
  {
    key: '/admin/spaceManage',
    label: '空间管理',
    title: '空间管理',
    access: ACCESS_ENUM.ADMIN,
  },
]

const router = useRouter()
const route = useRoute()

const onMenuClick = ({ key }: { key: string }) => {
  router.push({
    path: key,
  })
}

// 跳转到个人中心
const goToProfile = () => {
  router.push('/user/profile')
}

// 用户注销
const doLogout = async () => {
  const res = await logout()
  console.log(res)
  if (res.data.code === 0) {
    loginUserStore.setLoginUser({
      userName: '未登录',
    })
    message.success('退出登录成功')
    await router.push('/user/login')
  } else {
    message.error('退出登录失败，' + res.data.message)
  }
}

// 过滤菜单项（根据权限）
const filterMenus = (menus: MenuItemWithAccess[]): MenuProps['items'] => {
  return menus?.filter((menu) => {
    // 如果菜单配置了权限，则检查权限
    if (menu.access) {
      return checkAccess(loginUser.value, menu.access as ACCESS_TYPE)
    }
    // 默认显示
    return true
  }) as MenuProps['items']
}

// 展示在菜单的路由数组
const items = computed<MenuProps['items']>(() => filterMenus(originItems))

</script>

<style scoped>
#globalHeader,
#globalHeader :deep(.ant-row) {
  height: 100%;
}

#globalHeader :deep(.ant-col) {
  display: flex;
  align-items: center;
}

.brand-link,
.brand-link picture,
.logo {
  display: block;
}

.logo {
  width: auto;
  height: 44px;
}

.user-login-status {
  display: flex;
  justify-content: flex-end;
  width: 100%;
  white-space: nowrap;
}

#globalHeader :deep(.ant-menu-horizontal) {
  flex: 1;
  min-width: 0;
  border-bottom: none;
  background: transparent;
}
.cloud-drive-link {
  flex: none;
  margin-inline: 12px 24px;
  color: #374d60;
  white-space: nowrap;
}
.cloud-drive-link:hover { color: #1677ff; }

@media (max-width: 900px) {
  #globalHeader :deep(.ant-row > .ant-col:nth-child(2)) {
    display: none;
  }

  #globalHeader :deep(.ant-row > .ant-col:first-child) {
    flex: 1 1 auto !important;
  }
}

@media (max-width: 480px) {
  .logo {
    height: 36px;
  }

  .user-login-status :deep(.ant-space-item:last-child) {
    display: none;
  }
}
</style>
