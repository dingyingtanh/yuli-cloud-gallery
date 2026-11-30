<template>
  <a-modal
    class="image-cropper"
    v-model:open="visible"
    title="编辑图片"
    :footer="false"
    @cancel="closeModal"
  >
    <div class="image-cropper">
      <vue-cropper
        v-if="cropperImageUrl"
        ref="cropperRef"
        :img="cropperImageUrl"
        :autoCrop="true"
        :fixedBox="false"
        :centerBox="true"
        :canMoveBox="true"
        :info="true"
        outputType="png"
      />
      <div style="margin-bottom: 16px" />
      <!-- 协同编辑操作 -->
      <div class="image-edit-actions" v-if="isTeamSpace">
        <a-space>
          <a-button v-if="editingUser" disabled>{{ editingUser.userName }} 正在编辑</a-button>
          <a-button v-if="canEnterEdit" type="primary" ghost @click="enterEdit">进入编辑</a-button>
          <a-button v-if="canExitEdit" danger ghost @click="exitEdit">退出编辑</a-button>
        </a-space>
      </div>
      <div style="margin-bottom: 16px" />
      <!-- 图片操作 -->
      <div class="image-cropper-actions">
        <a-space>
          <a-button @click="rotateLeft" :disabled="!canEdit">向左旋转</a-button>
          <a-button @click="rotateRight" :disabled="!canEdit">向右旋转</a-button>
          <a-button @click="changeScale(1)" :disabled="!canEdit">放大</a-button>
          <a-button @click="changeScale(-1)" :disabled="!canEdit">缩小</a-button>
          <a-button type="primary" :loading="loading" :disabled="!canEdit" @click="handleConfirm"
            >确认
          </a-button>
        </a-space>
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { uploadPicture } from '@/services/api/pictureController.ts'
import { message } from 'ant-design-vue'
import { configuredUrl } from '@/utils/configuredUrl'
import { useLonginUserStore } from '@/stores/useLonginUserStore'
import PictureEditWebSocket from '@/utils/pictureEditWebSocket.ts'
import { PICTURE_EDIT_ACTION_ENUM, PICTURE_EDIT_MESSAGE_TYPE_ENUM } from '@/constants/picture.ts'
import { SPACE_TYPE_ENUM } from '@/constants/space.ts'

interface Props {
  imageUrl?: string
  picture?: API.PictureVO
  spaceId?: string | number
  space?: API.SpaceVO
  onSuccess?: (newPicture: API.PictureVO) => void
}

const props = defineProps<Props>()

// 是否为团队空间
const isTeamSpace = computed(() => {
  return props.space?.spaceType === SPACE_TYPE_ENUM.TEAM
})

// 编辑器组件的引用
const cropperRef = ref()

// // 向左旋转
// const rotateLeft = () => {
//   cropperRef.value?.rotateLeft()
// }
//
// // 向右旋转
// const rotateRight = () => {
//   cropperRef.value?.rotateRight()
// }
//
// // 缩放
// const changeScale = (num: number) => {
//   cropperRef.value?.changeScale(num)
// }

// 是否可见
const visible = ref(false)
const cropperImageUrl = ref('')

// 仅将配置的 COS 源交给站点代理，其他地址使用原有路径。
const cosOrigin = configuredUrl(import.meta.env.VITE_COS_ORIGIN)?.origin
const getProxiedImageUrl = (url: string): string => {
  const image = configuredUrl(url)
  if (image && image.origin === cosOrigin) {
    return '/cos-image' + image.pathname + image.search
  }
  return url
}

// 通过代理获取图片并转为 Base64 格式
const fetchImageAsBase64 = async (url: string): Promise<string> => {
  const proxiedUrl = getProxiedImageUrl(url)
  const response = await fetch(proxiedUrl)
  if (!response.ok) throw new Error('图片请求失败')
  const blob = await response.blob()
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onloadend = () => resolve(reader.result as string)
    reader.onerror = reject
    reader.readAsDataURL(blob)
  })
}

// 打开弹窗
let modalGeneration = 0
const openModal = async () => {
  const generation = ++modalGeneration
  if (props.imageUrl) {
    try {
      // 尝试通过代理获取 Base64 格式的图片
      const image = await fetchImageAsBase64(props.imageUrl)
      if (generation !== modalGeneration) return
      cropperImageUrl.value = image
    } catch {
      // 如果失败，使用原始 URL
      if (generation !== modalGeneration) return
      cropperImageUrl.value = props.imageUrl
    }
  }
  visible.value = true
  // 团队空间打开弹窗时再建立 WebSocket 连接
  if (isTeamSpace.value) {
    initWebsocket()
  }
}

// // 关闭弹窗
// const closeModal = () => {
//   visible.value = false
//   cropperImageUrl.value = ''
// }

// 暴露函数给父组件
defineExpose({
  openModal,
})

// 缩放比例
const changeScale = (num: number) => {
  cropperRef.value?.changeScale(num)
  if (num > 0) {
    editAction(PICTURE_EDIT_ACTION_ENUM.ZOOM_IN)
  } else {
    editAction(PICTURE_EDIT_ACTION_ENUM.ZOOM_OUT)
  }
}

// 向左旋转
const rotateLeft = () => {
  cropperRef.value?.rotateLeft()
  editAction(PICTURE_EDIT_ACTION_ENUM.ROTATE_LEFT)
}

// 向右旋转
const rotateRight = () => {
  cropperRef.value?.rotateRight()
  editAction(PICTURE_EDIT_ACTION_ENUM.ROTATE_RIGHT)
}

// --------- 实时编辑 ---------
const loginUserStore = useLonginUserStore()
const connected = ref(false)
const ownsEdit = ref(false)
// 正在编辑的用户
const editingUser = ref<API.UserVO>()
// 没有用户正在编辑中，可进入编辑
const canEnterEdit = computed(() => {
  return connected.value && !editingUser.value
})
// 正在编辑的用户是本人，可退出编辑
const canExitEdit = computed(() => {
  return connected.value && ownsEdit.value
})
// 可以编辑
const canEdit = computed(() => {
  // 不是团队空间，则默认可编辑
  if (!isTeamSpace.value) {
    return !props.spaceId || !!props.space
  }
  return connected.value && ownsEdit.value
})

let websocket: PictureEditWebSocket | null

// 初始化 WebSocket 连接，绑定事件
const initWebsocket = () => {
  const pictureId = props.picture?.id
  if (!pictureId || !visible.value) {
    return
  }
  // 防止之前的连接未释放
  if (websocket) {
    websocket.disconnect()
  }
  // 创建 WebSocket 实例
  websocket = new PictureEditWebSocket(pictureId)
  connected.value = false
  ownsEdit.value = false
  editingUser.value = undefined
  websocket.on('open', () => { connected.value = true })
  websocket.on('close', () => {
    connected.value = false
    ownsEdit.value = false
    editingUser.value = undefined
    if (visible.value) message.warning('协作连接已断开，请重新打开编辑器')
  })

  // 监听通知消息
  websocket.on(PICTURE_EDIT_MESSAGE_TYPE_ENUM.INFO, (msg: any) => {
    console.log('收到通知消息：', msg)
    message.info(msg.message)
  })

  // 监听错误消息
  websocket.on(PICTURE_EDIT_MESSAGE_TYPE_ENUM.ERROR, (msg: any) => {
    console.log('收到错误消息：', msg)
    message.error(msg.message)
  })

  // 监听进入编辑状态消息
  websocket.on(PICTURE_EDIT_MESSAGE_TYPE_ENUM.ENTER_EDIT, (msg: any) => {
    console.log('收到进入编辑状态消息：', msg)
    message.info(msg.message)
    ownsEdit.value = msg.ownsEdit ?? (msg.user?.id != null && msg.user.id === loginUserStore.loginUser.id)
    editingUser.value = msg.user
  })

  // 监听编辑操作消息
  websocket.on(PICTURE_EDIT_MESSAGE_TYPE_ENUM.EDIT_ACTION, (msg: any) => {
    console.log('收到编辑操作消息：', msg)
    message.info(msg.message)
    switch (msg.editAction) {
      case PICTURE_EDIT_ACTION_ENUM.ROTATE_LEFT:
        cropperRef.value?.rotateLeft()
        break
      case PICTURE_EDIT_ACTION_ENUM.ROTATE_RIGHT:
        cropperRef.value?.rotateRight()
        break
      case PICTURE_EDIT_ACTION_ENUM.ZOOM_IN:
        cropperRef.value?.changeScale(1)
        break
      case PICTURE_EDIT_ACTION_ENUM.ZOOM_OUT:
        cropperRef.value?.changeScale(-1)
        break
    }
  })

  // 监听退出编辑状态消息
  websocket.on(PICTURE_EDIT_MESSAGE_TYPE_ENUM.EXIT_EDIT, (msg: any) => {
    console.log('收到退出编辑状态消息：', msg)
    message.info(msg.message)
    editingUser.value = undefined
    ownsEdit.value = false
  })
  websocket.connect()
}

watch(isTeamSpace, (team) => {
  if (team && visible.value) initWebsocket()
})

// 关闭弹窗
const closeModal = () => {
  modalGeneration++
  visible.value = false
  connected.value = false
  ownsEdit.value = false
  // 断开连接
  if (websocket) {
    websocket.disconnect()
  }
  editingUser.value = undefined
}

onUnmounted(closeModal)

// 进入编辑状态
const enterEdit = () => {
  if (websocket) {
    // 发送进入编辑状态的消息
    websocket.sendMessage({
      type: PICTURE_EDIT_MESSAGE_TYPE_ENUM.ENTER_EDIT,
    })
  }
}

// 退出编辑状态
const exitEdit = () => {
  if (websocket) {
    // 发送退出编辑状态的消息
    websocket.sendMessage({
      type: PICTURE_EDIT_MESSAGE_TYPE_ENUM.EXIT_EDIT,
    })
  }
}

// 编辑图片操作
const editAction = (action: string) => {
  if (websocket) {
    // 发送编辑操作的请求
    websocket.sendMessage({
      type: PICTURE_EDIT_MESSAGE_TYPE_ENUM.EDIT_ACTION,
      editAction: action,
    })
  }
}

const loading = ref<boolean>(false)

// 确认裁剪
const handleConfirm = () => {
  cropperRef.value.getCropBlob((blob: Blob) => {
    const fileName = (props.picture?.name || 'image') + '.png'
    const file = new File([blob], fileName, { type: blob.type })
    // 上传图片
    handleUpload({ file })
  })
}

/**
 * 上传
 * @param file
 */
const handleUpload = async ({ file }: { file: File }) => {
  loading.value = true
  try {
    const params: API.PictureUploadRequest = props.picture ? { id: props.picture.id } : {}
    params.spaceId = props.spaceId
    const res = await uploadPicture(params, file)
    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
      closeModal()
    } else {
      message.error('图片上传失败，' + res.data.message)
    }
    // eslint-disable-next-line @typescript-eslint/no-unused-vars
  } catch (error) {
    message.error('图片上传失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.image-cropper {
  text-align: center;
}

.image-cropper .vue-cropper {
  height: 400px;
}
</style>
