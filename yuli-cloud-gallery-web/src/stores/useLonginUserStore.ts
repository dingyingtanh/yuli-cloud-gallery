import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getLoingUser } from '@/services/api/userController.ts'

export const useLonginUserStore = defineStore('loginUser', () => {
  const loginUser = ref<API.LoginUserVO>({
    userName: '未登录',
  })

  const loginError = ref<string | null>(null)

  async function fetchLoginUser() {
    try {
      const res = await getLoingUser()
      if (res.data.code === 0 && res.data.data) {
        loginUser.value = res.data.data
        loginError.value = null
      }
    } catch (error) {
      console.warn('获取登录用户信息失败:', error)
      loginError.value = '网络连接异常，请检查后端服务是否正常运行'
    }
  }

  function setLoginUser(newLoginUser: API.LoginUserVO) {
    loginUser.value = newLoginUser
    loginError.value = null
  }

  return { loginUser, loginError, fetchLoginUser, setLoginUser }
})
