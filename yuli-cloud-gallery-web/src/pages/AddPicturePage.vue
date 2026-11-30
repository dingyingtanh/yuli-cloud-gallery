<template>
  <div id="addPicturePage">
    <header class="upload-heading">
      <h1>{{ route.query?.id ? '修改图片' : '上传图片' }}</h1>
      <span v-if="picture?.picWidth && picture.picHeight" class="resolution">
        {{ picture.picWidth }} × {{ picture.picHeight }} px
      </span>
    </header>
    <a-skeleton v-if="loadingPicture" active />
    <a-result
      v-else-if="loadError"
      status="warning"
      title="无法加载待修改的图片"
      :sub-title="loadError"
    >
      <template #extra><a-button @click="loadPicture">重新加载</a-button></template>
    </a-result>
    <div v-else :key="formContext">
      <PicturePublication :picture="picture" :space-id="spaceId" :space-name="space?.spaceName" />
      <a-tabs v-model:activeKey="uploadType">
        <a-tab-pane key="file" tab="文件上传">
          <!-- 图片上传组件 -->
          <PictureUpload :picture="picture" :spaceId="spaceId" :onSuccess="onSuccess" />
        </a-tab-pane>
        <a-tab-pane v-if="spaceId && !route.query.id && !picture" key="batch" tab="批量导入">
          <SpaceUploadQueue :space-id="String(spaceId)" />
        </a-tab-pane>
        <a-tab-pane key="url" tab="URL 上传" force-render>
          <!-- URL 图片上传组件 -->
          <UrlPictureUpload :picture="picture" :spaceId="spaceId" :onSuccess="onSuccess" />
        </a-tab-pane>
      </a-tabs>
      <!-- 图片编辑 -->
      <div v-if="picture" class="edit-bar">
        <a-space size="middle">
          <a-button :icon="h(EditOutlined)" @click="imageCropperRef?.openModal()"
            >编辑图片</a-button
          >
          <a-button
            type="primary"
            :icon="h(FullscreenOutlined)"
            @click="imageOutPaintingRef?.openModal()"
          >
            AI 扩图
          </a-button>
        </a-space>
        <ImageCropper
          ref="imageCropperRef"
          :imageUrl="picture?.url"
          :picture="picture"
          :spaceId="spaceId"
          :space="space"
          :onSuccess="onSuccess"
        />
        <ImageOutPainting
          ref="imageOutPaintingRef"
          :picture="picture"
          :spaceId="spaceId"
          :onSuccess="onSuccess"
        />
      </div>
      <a-form v-if="picture" layout="vertical" :model="pictureForm" @finish="handleSubmit">
        <a-form-item label="名称" name="name">
          <a-input v-model:value="pictureForm.name" placeholder="请输入名称" />
        </a-form-item>
        <a-form-item label="简介" name="introduction">
          <a-textarea
            v-model:value="pictureForm.introduction"
            placeholder="请输入简介"
            :rows="2"
            autoSize
            allowClear
          />
        </a-form-item>
        <a-form-item label="分类（选填）" name="category">
          <a-auto-complete
            v-model:value="pictureForm.category"
            :options="categoryOptions"
            placeholder="选择已有分类，或输入自定义分类"
            allowClear
          />
        </a-form-item>
        <a-form-item label="标签" name="tags">
          <a-select
            v-model:value="pictureForm.tags"
            :options="tagOptions"
            mode="tags"
            placeholder="请输入标签"
            allowClear
          />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit" :loading="saving" style="width: 100%">
            {{ route.query.from === 'submissions' ? '保存并重新提交审核' : '保存图片信息' }}
          </a-button>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { EditOutlined, FullscreenOutlined } from '@ant-design/icons-vue'
import PicturePublication from '@/components/PicturePublication.vue'
import PictureUpload from '@/components/PictureUpload.vue'
import SpaceUploadQueue from '@/components/SpaceUploadQueue.vue'
import UrlPictureUpload from '@/components/UrlPictureUpload.vue'
import ImageCropper from '@/components/ImageCropper.vue'
import ImageOutPainting from '@/components/ImageOutPainting.vue'
import {
  editPicture,
  getPictureVoById,
  listPictureTagCategory,
} from '@/services/api/pictureController'
import { getSpaceVoById } from '@/services/api/spaceController'

const route = useRoute()
const router = useRouter()
const picture = ref<API.PictureVO>()
const pictureForm = reactive<API.PictureEditRequest>({})
const uploadType = ref<'file' | 'url' | 'batch'>('file')
const loadingPicture = ref(false)
const loadError = ref('')
const saving = ref(false)
const formContext = computed(() => JSON.stringify([route.query.id, route.query.spaceId]))
const spaceId = computed(() => {
  if (picture.value) return picture.value.spaceId ?? undefined
  return typeof route.query.spaceId === 'string' ? route.query.spaceId : undefined
})
const space = ref<API.SpaceVO>()
const categoryOptions = ref<{ value: string }[]>([])
const tagOptions = ref<{ value: string }[]>([])
const imageCropperRef = ref<InstanceType<typeof ImageCropper>>()
const imageOutPaintingRef = ref<InstanceType<typeof ImageOutPainting>>()

const onSuccess = computed(() => {
  const context = formContext.value
  return (uploaded: API.PictureVO) => {
    if (context !== formContext.value) return
    if (!picture.value || pictureForm.name === picture.value.name) pictureForm.name = uploaded.name
    picture.value = uploaded
  }
})

async function loadPicture() {
  const context = formContext.value
  const id = route.query.id
  picture.value = undefined
  Object.assign(pictureForm, {
    name: undefined,
    introduction: undefined,
    tags: [],
    category: undefined,
  })
  loadError.value = ''
  loadingPicture.value = false
  saving.value = false
  uploadType.value = 'file'
  if (id == null) return
  if (typeof id !== 'string' || !id) {
    loadError.value = '图片编号无效'
    return
  }
  loadingPicture.value = true
  try {
    const { data } = await getPictureVoById({ id })
    if (context !== formContext.value) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '获取图片失败')
    const record = data.data
    picture.value = record
    Object.assign(pictureForm, {
      name: record.name,
      introduction: record.introduction,
      tags: record.tags ?? [],
      category: record.category,
    })
  } catch (error) {
    if (context === formContext.value)
      loadError.value = error instanceof Error ? error.message : '请重试'
  } finally {
    if (context === formContext.value) loadingPicture.value = false
  }
}
watch(formContext, loadPicture, { immediate: true })

async function handleSubmit() {
  const id = picture.value?.id
  if (!id || saving.value) return
  const context = formContext.value
  const payload = {
    ...pictureForm,
    category: pictureForm.category?.trim() || '',
    id,
    spaceId: spaceId.value,
  }
  saving.value = true
  try {
    const { data } = await editPicture(payload)
    if (context !== formContext.value) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '请重试')
    if (route.query.from === 'submissions' && !spaceId.value) {
      message.success('已重新提交审核')
      await router.replace({ path: '/user/profile', hash: '#submissions' })
      return
    }
    message.success('图片信息已保存')
    await router.replace({ name: '图片详情', params: { id } })
  } catch (error) {
    if (context === formContext.value)
      message.error('保存失败，' + (error instanceof Error ? error.message : '请重试'))
  } finally {
    if (context === formContext.value) saving.value = false
  }
}

onMounted(async () => {
  try {
    const { data } = await listPictureTagCategory()
    if (data.code !== 0 || !data.data) throw new Error(data.message || '请重试')
    tagOptions.value = (data.data.tagList ?? []).map((value) => ({ value }))
    categoryOptions.value = (data.data.categoryList ?? []).map((value) => ({ value }))
  } catch {
    message.warning('分类和标签暂时无法加载，仍可手动输入')
  }
})

watch(
  spaceId,
  async (id) => {
    space.value = undefined
    if (!id) return
    try {
      const { data } = await getSpaceVoById({ id })
      if (spaceId.value === id && data.code === 0 && data.data) space.value = data.data
    } catch {
      // 空间名称暂不可用时，页面仍显示准确的空间编号。
    }
  },
  { immediate: true },
)
</script>

<style scoped>
#addPicturePage {
  max-width: 760px;
  margin: 0 auto;
  padding: clamp(18px, 4vw, 40px);
  background: white;
  border: 1px solid #dce5e9;
  border-radius: 16px;
}
.upload-heading {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 12px;
}
h1 {
  margin: 0;
  color: #183b49;
  font-size: 26px;
}
.resolution {
  color: #526876;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}
.edit-bar {
  display: flex;
  justify-content: flex-end;
  margin: 16px 0 24px;
}
@media (max-width: 575px) {
  #addPicturePage {
    padding: 18px 14px;
  }
}
</style>
