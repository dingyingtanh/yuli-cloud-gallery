import { createRouter, createWebHistory } from 'vue-router'
import BasicLayout from '@/layouts/BasicLayout.vue'
import HomeView from '@/pages/HomeView.vue'
import UserLoginPage from '@/pages/user/UserLoginPage.vue'
import UserRegisterPage from '@/pages/user/UserRegisterPage.vue'
import ProfilePage from '@/pages/user/ProfilePage.vue'
import UserManagePage from '@/pages/admin/UserManagePage.vue'
import NoAuthPage from '@/pages/NoAuthPage.vue'
import ACCESS_ENUM from '@/access/accessEnum.ts'
import type { ACCESS_TYPE } from '@/access/accessEnum.ts'
import AddPicturePage from '@/pages/AddPicturePage.vue'
import PictureManagePage from '@/pages/admin/PictureManagePage.vue'
import PictureDetailPage from '@/pages/PictureDetailPage.vue'
import AddPictureBatchPage from '@/pages/AddPictureBatchPage.vue'
import SpaceManagePage from '@/pages/admin/SpaceManagePage.vue'
import AddSpacePage from '@/pages/AddSpacePage.vue'
import SpaceDetailPage from '@/pages/SpaceDetailPage.vue'
import MySpacePage from '@/pages/MySpacePage.vue'
import SearchPicturePage from '@/pages/SearchPicturePage.vue'
import SpaceAnalyzePage from '@/pages/SpaceAnalyzePage.vue'
import SpaceUserManagePage from '@/pages/admin/SpaceUserManagePage.vue'

declare module 'vue-router' {
  interface RouteMeta {
    access?: ACCESS_TYPE
    layout?: boolean
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: '主页',
      component: BasicLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: HomeView,
        },
        {
          path: '/admin/userManage',
          name: '用户管理',
          component: UserManagePage,
          meta: {
            access: ACCESS_ENUM.ADMIN,
          },
        },
        {
          path: '/about',
          name: 'about',
          component: () => import('@/pages/AboutView.vue'),
        },
        {
          path: '/others',
          name: 'cloudDrive',
          component: () => import('@/pages/CloudDrivePage.vue'),
        },
        {
          path: '/user/profile',
          name: '个人中心',
          component: ProfilePage,
          meta: {
            access: ACCESS_ENUM.USER,
          },
        },
        {
          path: '/add_picture',
          name: '创建图片',
          component: AddPicturePage,
        },
        {
          path: '/picture/:id',
          name: '图片详情',
          component: PictureDetailPage,
          props: true,
        },
        {
          path: '/add_picture/batch',
          name: '批量创建图片',
          component: AddPictureBatchPage,
          meta: {
            access: ACCESS_ENUM.USER,
          },
        },
        {
          path: '/admin/pictureManage',
          name: '图片管理',
          component: PictureManagePage,
          meta: {
            access: ACCESS_ENUM.ADMIN,
          },
        },
        {
          path: '/admin/spaceManage',
          name: '空间管理',
          component: SpaceManagePage,
          meta: {
            access: ACCESS_ENUM.ADMIN,
          },
        },
        {
          path: '/add_space',
          name: '创建空间',
          component: AddSpacePage,
        },
        {
          path: '/my_space',
          name: '我的空间',
          component: MySpacePage,
        },
        {
          path: '/space/:id',
          name: '空间详情',
          component: SpaceDetailPage,
          props: true,
        },
        {
          path: '/search_picture',
          name: '图片搜索',
          component: SearchPicturePage,
        },
        {
          path: '/space_analyze',
          name: '空间分析',
          component: SpaceAnalyzePage,
        },
        {
          path: '/spaceUserManage/:id',
          name: '空间成员管理',
          component: SpaceUserManagePage,
          props: true,
        },
      ],
    },
    {
      path: '/user/login',
      name: '用户登录',
      component: UserLoginPage,
    },
    {
      path: '/user/register',
      name: '用户注册',
      component: UserRegisterPage,
    },
    {
      path: '/not-Login',
      name: 'noAccess',
      component: NoAuthPage,
    },
  ],
})

export default router
