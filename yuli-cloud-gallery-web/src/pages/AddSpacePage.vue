<template>
  <div id="addSpacePage">
    <h2 style="margin-bottom: 16px">
      {{ route.query?.id ? '修改' : '创建' }}{{ SPACE_TYPE_MAP[spaceType] }}
    </h2>
    <!-- 空间信息表单 -->
    <a-form layout="vertical" :model="formData" @finish="handleSubmit">
      <a-form-item label="空间名称" name="spaceName">
        <a-input v-model:value="formData.spaceName" placeholder="请输入空间名称" allow-clear />
      </a-form-item>
      <a-form-item label="空间级别" name="spaceLevel">
        <a-select
          v-model:value="formData.spaceLevel"
          :options="SPACE_LEVEL_OPTIONS"
          placeholder="请输入空间级别"
          style="min-width: 180px"
          allow-clear
        />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" html-type="submit" style="width: 100%" :loading="loading">
          提交
        </a-button>
      </a-form-item>
    </a-form>
    <a-card title="空间级别介绍">
      <a-typography-paragraph>
        * 目前仅支持开通普通版，如需升级空间，请联系
        <a v-if="SUPPORT_URL" :href="SUPPORT_URL" target="_blank" rel="noopener">管理员</a>
        <template v-else>管理员</template>。
      </a-typography-paragraph>
      <a-typography-paragraph v-for="spaceLevel in spaceLevelList">
        {{ spaceLevel.text }}： 大小 {{ formatSize(spaceLevel.maxSize) }}， 数量
        {{ spaceLevel.maxCount }}
      </a-typography-paragraph>
    </a-card>

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  SPACE_LEVEL_ENUM,
  SPACE_LEVEL_OPTIONS,
  SPACE_TYPE_ENUM,
  SPACE_TYPE_MAP
} from '@/constants/space.ts'
import { addSpace, listSpaceLevel } from '@/services/api/spaceController.ts'
import { message } from 'ant-design-vue'
import router from '@/router'
import { formatSize } from '@/utils'
import { SUPPORT_URL } from '@/constants/links'
import { useTeamSpaceStore } from '@/stores/useTeamSpaceStore.ts'

const route = useRoute()
const teamSpaceStore = useTeamSpaceStore()

const formData = reactive<API.SpaceAddRequest | API.SpaceUpdateRequest>({
  spaceName: '',
  spaceLevel: SPACE_LEVEL_ENUM.COMMON,
})
const loading = ref(false)

const spaceType = computed(() => {
  // console.log('colorValue:', route.query?.type)
  if (route.query?.type) {
    return Number(route.query.type)
  } else {
    return SPACE_TYPE_ENUM.PRIVATE
  }
})
// const spaceLevelList = ref<API.SpaceLevel[]>([])

const handleSubmit = async (values: never) => {
  loading.value = true;
  const res = await addSpace({
    ...formData,
    spaceType: spaceType.value,
  })
  if (res.data.code === 0 && res.data.data) {
    message.success("创建成功")
    // 创建团队空间成功后，同步刷新侧边栏"我的团队"列表
    if (spaceType.value === SPACE_TYPE_ENUM.TEAM) {
      teamSpaceStore.fetchTeamSpaceList()
    }
    await router.push({
      path: `/space/${res.data.data}`,
    })
  } else {
    message.error('创建失败，' + res.data.message)
  }
  loading.value = false;
}

// 获取空间级别
const spaceLevelList = ref<Array<API.SpaceLevel & { maxCount?: number }>>([])
const fetchSpaceLevelList = async () => {
  const res = await listSpaceLevel()
  if (res.data.code === 0 && res.data.data) {
    spaceLevelList.value = res.data.data
  } else {
    message.error('加载空间级别失败，' + res.data.message)
  }
}

onMounted(() => {
  fetchSpaceLevelList()
})

</script>

<style scoped>
#addSpacePage {
  max-width: 720px;
  margin: 0 auto;
}
</style>
