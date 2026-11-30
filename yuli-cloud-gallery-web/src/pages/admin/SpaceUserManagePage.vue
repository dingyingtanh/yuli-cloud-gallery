<script lang="ts" setup>
// 表格列
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { reactive, ref, watch } from 'vue'
import {
  addSpaceUser,
  deleteSpaceUser,
  editSpaceUser,
  listSpaceUser,
} from '@/services/api/spaceUserController.ts'
import { SPACE_ROLE_OPTIONS } from '@/constants/space.ts'

const columns = [
  {
    title: '用户',
    dataIndex: 'userInfo',
  },
  {
    title: '角色',
    dataIndex: 'spaceRole',
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
  },
  {
    title: '操作',
    key: 'action',
  },
]
// 定义属性
interface Props {
  id: string
}

const props = defineProps<Props>()

// 数据
const dataList = ref<API.SpaceUserVO[]>([])
const formData = reactive<API.SpaceUserAddRequest>({})

// 获取数据
const fetchData = async () => {
  const spaceId = props.id
  if (!spaceId) {
    return
  }
  const res = await listSpaceUser({
    spaceId,
  })
  if (props.id !== spaceId) return
  if (res.data.data) {
    dataList.value = res.data.data ?? []
  } else {
    message.error('获取数据失败，' + res.data.message)
  }
}

watch(() => props.id, () => {
  dataList.value = []
  void fetchData()
}, { immediate: true })

const editSpaceRole = async (value: string, record: API.SpaceUserVO) => {
  try {
    const res = await editSpaceUser({ id: record.id, spaceRole: value })
    if (res.data.code !== 0) throw new Error(res.data.message || '角色修改失败')
    record.spaceRole = value
    message.success('修改成功')
  } catch (error) {
    message.error(error instanceof Error ? error.message : '角色修改失败')
    await fetchData()
  }
}

const doDelete = async (id?: string | number) => {
  if (!id) {
    return
  }
  const res = await deleteSpaceUser({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    // 刷新数据
    fetchData()
  } else {
    message.error('删除失败')
  }
}
// 创建成员
const handleSubmit = async () => {
  const spaceId = props.id
  if (!spaceId) {
    return
  }
  const res = await addSpaceUser({
    spaceId,
    ...formData,
  })
  if (res.data.code === 0) {
    message.success('添加成功')
    // 刷新数据
    fetchData()
  } else {
    message.error('添加失败，' + res.data.message)
  }
}

</script>

<template>
  <a-form layout="inline" :model="formData" @finish="handleSubmit">
    <a-form-item label="用户 id" name="userId">
      <a-input v-model:value="formData.userId" placeholder="请输入用户 id" allow-clear />
    </a-form-item>
    <a-form-item>
      <a-button type="primary" html-type="submit">添加用户</a-button>
    </a-form-item>
  </a-form>
  <a-table :columns="columns" :data-source="dataList">
    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'userInfo'">
        <a-space>
          <a-avatar :src="record.user?.userAvatar" />
          {{ record.user?.userName }}
        </a-space>
      </template>
      <template v-if="column.dataIndex === 'spaceRole'">
        <a-select
          :value="record.spaceRole"
          :options="SPACE_ROLE_OPTIONS"
          @change="(value: any) => editSpaceRole(value, record)"
        />
      </template>
      <template v-else-if="column.dataIndex === 'createTime'">
        {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
      </template>
      <template v-else-if="column.key === 'action'">
        <a-space wrap>
          <a-button type="link" danger @click="doDelete(record.id)">删除</a-button>
        </a-space>
      </template>
    </template>
  </a-table>
</template>

<style scoped></style>
