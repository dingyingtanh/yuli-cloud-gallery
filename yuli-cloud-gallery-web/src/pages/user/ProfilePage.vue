<template>
  <div id="profilePage">
    <a-card title="个人中心" :bordered="false">
      <a-form layout="vertical" :model="form" @finish="doSubmit">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="用户名">
              <a-input v-model:value="form.userName" placeholder="输入用户名" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="用户账号">
              <a-input v-model:value="form.userAccount" disabled />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="用户头像">
          <a-upload
            list-type="picture-card"
            :file-list="avatarFileList"
            :before-upload="beforeUpload"
            :custom-request="customUpload"
            accept="image/*"
            @preview="handlePreview"
            @remove="handleRemove"
          >
            <div v-if="avatarFileList.length < 1">
              <UploadOutlined />
              <div style="margin-top: 8px">上传</div>
            </div>
          </a-upload>
        </a-form-item>
        <a-form-item label="用户简介">
          <a-textarea v-model:value="form.userProfile" placeholder="输入简介" :rows="4" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit">保存修改</a-button>
          <a-button style="margin-left: 8px" @click="handleCancel">取消</a-button>
        </a-form-item>
      </a-form>
    </a-card>
    <MySubmissions />
  </div>
</template>

<script lang="ts" setup>
import { onMounted, reactive, ref } from 'vue'
import MySubmissions from '@/components/MySubmissions.vue'
import { message } from 'ant-design-vue'
import { UploadOutlined } from '@ant-design/icons-vue'
import { useRouter } from 'vue-router'
import { updateUser, getLoingUser } from '@/services/api/userController.ts'
import { useLonginUserStore } from '@/stores/useLonginUserStore.ts'
import request from '@/request'

const router = useRouter()
const loginUserStore = useLonginUserStore()

const avatarFileList = ref<any[]>([])

const beforeUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    message.error('请选择图片文件')
    return false
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    message.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

const customUpload = async ({ file, onSuccess }: { file: File & { uid?: string }; onSuccess: (arg0: { url?: string }) => void }) => {
  const formData = new FormData()
  formData.append('file', file)

  try {
    const res = await request.post('/user/avatar/upload', formData)
    if (res.data.code === 0 && res.data.data) {
      form.userAvatar = res.data.data
      avatarFileList.value = [{
        uid: file.uid,
        name: file.name,
        status: 'done',
        url: res.data.data,
      }]
      onSuccess({ url: res.data.data })
      message.success('头像上传成功')
    } else {
      message.error('头像上传失败，' + res.data.message)
    }
  } catch (error) {
    message.error('头像上传失败，' + (error as Error).message)
  }
}

// 预览图片
const handlePreview = (_file: { url?: string }) => {
  // 可以添加预览逻辑
}

// 移除图片
const handleRemove = (_file: { uid?: string }) => {
  avatarFileList.value = []
  form.userAvatar = ''
}

const form = reactive({
  id: undefined as number | undefined,
  userName: '',
  userAccount: '',
  userAvatar: '',
  userProfile: '',
})

const initForm = async () => {
  const res = await getLoingUser()
  if (res.data.code === 0 && res.data.data) {
    const user = res.data.data
    form.id = user.id
    form.userName = user.userName || ''
    form.userAccount = user.userAccount || ''
    form.userAvatar = user.userAvatar || ''
    form.userProfile = user.userProfile || ''
    // 初始化文件列表
    if (user.userAvatar) {
      avatarFileList.value = [{
        uid: '-1',
        name: 'avatar.png',
        status: 'done',
        url: user.userAvatar,
      }]
    } else {
      avatarFileList.value = []
    }
  }
}

// 取消操作
const handleCancel = () => {
  router.back()
}

const doSubmit = async () => {
  const res = await updateUser({
    id: form.id,
    userName: form.userName,
    userAvatar: form.userAvatar,
    userProfile: form.userProfile,
  })
  if (res.data.code === 0) {
    message.success('修改成功')
    // 同步更新全局用户状态 - 先更新本地表单数据到store，再fetch确保一致性
    loginUserStore.setLoginUser({
      ...loginUserStore.loginUser,
      userName: form.userName,
      userAvatar: form.userAvatar,
      userProfile: form.userProfile,
    })
    // 重新获取最新用户信息确保同步
    await loginUserStore.fetchLoginUser()
    router.back()
  } else {
    message.error('修改失败，' + res.data.message)
  }
}

onMounted(() => {
  initForm()
})
</script>

<style scoped>
#profilePage {
  max-width: 600px;
  margin: 0 auto;
  padding: 24px;
}
</style>
