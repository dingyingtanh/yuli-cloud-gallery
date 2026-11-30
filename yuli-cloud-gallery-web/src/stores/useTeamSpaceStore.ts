import { defineStore } from 'pinia'
import { ref } from 'vue'
import { listMyTeamSpace } from '@/services/api/spaceUserController.ts'
import { message } from 'ant-design-vue'

export const useTeamSpaceStore = defineStore('teamSpace', () => {
  const teamSpaceList = ref<API.SpaceUserVO[]>([])

  // 加载我的团队空间列表
  async function fetchTeamSpaceList() {
    const res = await listMyTeamSpace()
    if (res.data.code === 0 && res.data.data) {
      teamSpaceList.value = res.data.data
    } else {
      message.error('加载我的团队空间失败，' + res.data.message)
    }
  }

  return { teamSpaceList, fetchTeamSpaceList }
})
