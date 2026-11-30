import { useLonginUserStore } from '@/stores/useLonginUserStore'
import { message } from 'ant-design-vue'
import router from '@/router'
import checkAccess from '@/access/checkAccess'
import ACCESS_ENUM from '@/access/accessEnum'

// 是否为首次获取登录用户
let firstFetchLoginUser = true

/**
 * 全局权限校验
 */
router.beforeEach(async (to) => {
  const loginUserStore = useLonginUserStore()
  let loginUser = loginUserStore.loginUser
  
  // 首次访问时获取登录用户信息
  if (firstFetchLoginUser) {
    await loginUserStore.fetchLoginUser()
    loginUser = loginUserStore.loginUser
    firstFetchLoginUser = false
  }

  // 获取页面配置的所需权限（默认为不需要登录即可访问）
  const needAccess = to.meta?.access ?? ACCESS_ENUM.NOT_LOGIN

  // 检查当前用户是否有权限访问该页面
  const hasAccess = checkAccess(loginUser, needAccess)

  // 如果没有权限，跳转到无权限页面
  if (!hasAccess) {
    message.error('您没有权限访问该页面')
    return { path: '/not-Login', query: { redirect: to.fullPath } }
  }

  // 有权限，允许访问
  return true
})
