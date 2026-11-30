<template>
  <div class="picture-upload">
    <a-upload-dragger
      :accept="rules.accept"
      :disabled="loading"
      :multiple="false"
      :show-upload-list="false"
      :custom-request="handleUpload"
      :before-upload="beforeUpload"
    >
      <div v-if="loading" class="upload-prompt" role="status">
        <LoadingOutlined class="upload-icon" />
        <strong>正在上传图片…</strong>
      </div>
      <div v-else-if="picture?.url" class="uploaded-preview">
        <img :src="picture.url" :alt="picture.name || '已上传图片'" />
        <span>点击或拖入文件以更换图片</span>
      </div>
      <div v-else class="upload-prompt">
        <CloudUploadOutlined class="upload-icon" />
        <strong>将图片拖到这里，或点击选择</strong>
        <span>{{ rules.formatHint }} · 最大 {{ rules.maxSizeMb }} MB</span>
      </div>
    </a-upload-dragger>
  </div>
</template>

<script lang="ts" setup>
import { computed, ref } from 'vue'
import { pictureUploadRules } from '@/utils/pictureUploadRules'
import { CloudUploadOutlined, LoadingOutlined } from '@ant-design/icons-vue'
import { message, type UploadProps } from 'ant-design-vue'
import { uploadPicture } from '@/services/api/pictureController'

interface Props {
  picture?: API.PictureVO
  spaceId?: string | number
  onSuccess?: (picture: API.PictureVO) => void
}

const props = defineProps<Props>()
const loading = ref(false)
const rules = computed(() => pictureUploadRules(!!(props.spaceId || props.picture?.spaceId)))

const beforeUpload: NonNullable<UploadProps['beforeUpload']> = (file, files) => {
  if (loading.value || file !== files[0]) return false
  const error = rules.value.validate(file)
  if (error) message.error(error)
  return !error
}

const handleUpload: NonNullable<UploadProps['customRequest']> = async ({
  file,
  onSuccess,
  onError,
}) => {
  if (!(file instanceof File) || loading.value) return
  loading.value = true
  try {
    const { data } = await uploadPicture({ id: props.picture?.id, spaceId: props.spaceId }, file)
    if (data.code !== 0 || !data.data) throw new Error(data.message || '请重试')
    props.onSuccess?.(data.data)
    onSuccess?.(data.data)
    message.success('图片上传成功')
  } catch (error) {
    const cause = error instanceof Error ? error : new Error('请重试')
    onError?.(cause)
    message.error('图片上传失败，' + cause.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.picture-upload :deep(.ant-upload-drag) {
  overflow: hidden;
  border-color: #a8c7d1;
  border-radius: 12px;
  background: #f4f9fa;
}
.picture-upload :deep(.ant-upload-drag .ant-upload-btn) {
  padding: 0;
}
.upload-prompt,
.uploaded-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 210px;
  padding: 20px;
}
.upload-icon {
  font-size: 34px;
  color: #23687c;
}
.upload-prompt strong {
  font-size: 16px;
  color: #183c4a;
}
.upload-prompt span:last-child,
.uploaded-preview span {
  color: #566e78;
  font-size: 13px;
}
.uploaded-preview img {
  display: block;
  max-width: 100%;
  max-height: 400px;
  object-fit: contain;
}
</style>
