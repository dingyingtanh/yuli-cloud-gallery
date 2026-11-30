<template>
  <main id="pictureDetailPage">
    <nav aria-label="面包屑" class="breadcrumb">
      <RouterLink :to="picture?.spaceId ? `/space/${picture.spaceId}` : '/'">{{
        picture?.spaceId ? '空间图库' : '公共图库'
      }}</RouterLink
      ><span aria-hidden="true">/</span>图片详情
    </nav>

    <div v-if="loading" class="state-panel" role="status" aria-label="正在加载图片详情">
      <a-skeleton active :paragraph="{ rows: 5 }" />
    </div>
    <div v-else-if="error" class="state-panel" role="alert">
      <a-empty :description="error">
        <a-button @click="fetchPictureDetail">重新加载</a-button>
      </a-empty>
    </div>
    <div v-else-if="picture" class="detail-layout">
      <figure class="viewer">
        <div class="image-stage">
          <a-image
            v-if="imageUrl && !imageFailed"
            :src="imageUrl"
            :alt="picture.name || '图片预览'"
            :preview="{ visible: previewVisible, onVisibleChange: setPreviewVisible }"
            @error="imageFailed = true"
          />
          <a-empty v-else description="暂时无法显示图片" />
        </div>
        <figcaption>
          <span class="image-caption">
            <span v-if="picture.picFormat" class="file-format">{{ picture.picFormat }}</span>
            {{ dimensions }}
          </span>
          <a-button
            size="small"
            type="text"
            :icon="h(ExpandOutlined)"
            :disabled="!imageUrl || imageFailed"
            @click="setPreviewVisible(true)"
            >放大查看</a-button
          >
        </figcaption>
      </figure>

      <aside class="info-panel">
        <span class="category">{{ picture.category || '未分类' }}</span>
        <h1>{{ picture.name || '未命名图片' }}</h1>
        <div class="author">
          <a-avatar :size="28" :src="picture.userVO?.userAvatar"><UserOutlined /></a-avatar>
          <span>{{
            picture.userVO?.userName || (picture.userId ? '用户 ' + picture.userId : '未知作者')
          }}</span>
        </div>
        <p v-if="picture.introduction" class="description">{{ picture.introduction }}</p>
        <ul v-if="picture.tags?.length" class="tags" aria-label="图片标签">
          <li v-for="tag in picture.tags" :key="tag">{{ tag }}</li>
        </ul>
        <PicturePublication
          class="publication-details"
          :picture="picture"
          :space-id="picture.spaceId"
        />
        <section class="file-info" aria-labelledby="file-heading">
          <h2 id="file-heading">文件信息</h2>
          <dl>
            <div>
              <dt>文件大小</dt>
              <dd>{{ formatSize(picture.picSize) }}</dd>
            </div>
            <div v-if="picture.picWidth && picture.picHeight">
              <dt>宽高比</dt>
              <dd>{{ Number((picture.picWidth / picture.picHeight).toFixed(2)) }} : 1</dd>
            </div>
            <div v-if="picture.picColor">
              <dt>主色调</dt>
              <dd>
                <i class="swatch" :style="{ background: toHexColor(picture.picColor) }" />{{
                  toHexColor(picture.picColor)
                }}
              </dd>
            </div>
          </dl>
        </section>
        <div class="actions">
          <a-button
            type="primary"
            :icon="h(DownloadOutlined)"
            :disabled="!picture.url"
            @click="downloadImage(picture.url)"
            >下载图片</a-button
          >
          <RouterLink v-if="!picture.spaceId && picture.reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS"
            :to="{ path: '/search_picture', query: { pictureId: String(picture.id) } }">
            以图搜图
          </RouterLink>
          <a-button :icon="h(ShareAltOutlined)" @click="doShare">分享</a-button>
        </div>
        <a-space v-if="canEdit || canDelete" wrap class="manage-actions">
          <a-button v-if="canEdit" type="text" :icon="h(EditOutlined)" @click="doEdit"
            >编辑</a-button
          >
          <a-button v-if="canDelete" type="text" :icon="h(DeleteOutlined)" danger @click="doDelete"
            >删除</a-button
          >
        </a-space>
      </aside>
    </div>
    <ShareModal ref="shareModalRef" />
  </main>
</template>

<script setup lang="ts">
import { computed, h, ref, watch } from 'vue'
import { message, Modal } from 'ant-design-vue'
import {
  DeleteOutlined,
  DownloadOutlined,
  EditOutlined,
  ExpandOutlined,
  ShareAltOutlined,
  UserOutlined,
} from '@ant-design/icons-vue'
import { useRouter } from 'vue-router'
import { PIC_REVIEW_STATUS_ENUM } from '@/constants/picture'
import { downloadImage, formatSize, toHexColor } from '@/utils'
import { deletePicture, getPictureVoById } from '@/services/api/pictureController'
import ShareModal from '@/components/ShareModal.vue'
import PicturePublication from '@/components/PicturePublication.vue'
import { SPACE_PERMISSION_ENUM } from '@/constants/space'

const props = defineProps<{ id: string | number }>()
const router = useRouter()
const picture = ref<API.PictureVO & { permissionList?: string[] }>()
const loading = ref(true)
const error = ref('')
const imageFailed = ref(false)
const previewVisible = ref(false)
const shareModalRef = ref<InstanceType<typeof ShareModal>>()

const imageUrl = computed(() => picture.value?.url || picture.value?.thumbnailUrl)
const dimensions = computed(() => {
  const { picWidth, picHeight } = picture.value ?? {}
  return picWidth && picHeight ? `${picWidth} × ${picHeight} px` : ''
})

const permissions = computed(
  () => picture.value?.permissions ?? picture.value?.permissionList ?? [],
)
const canEdit = computed(() => permissions.value.includes(SPACE_PERMISSION_ENUM.PICTURE_EDIT))
const canDelete = computed(() => permissions.value.includes(SPACE_PERMISSION_ENUM.PICTURE_DELETE))

function setPreviewVisible(visible: boolean) {
  previewVisible.value = visible
}

let requestNumber = 0

async function fetchPictureDetail() {
  const request = ++requestNumber
  const params = { id: props.id }
  loading.value = true
  error.value = ''
  picture.value = undefined
  imageFailed.value = false
  previewVisible.value = false
  try {
    const { data } = await getPictureVoById(params)
    if (data.code !== 0 || !data.data) throw new Error(data.message || '获取图片详情失败')
    if (request === requestNumber) picture.value = data.data
  } catch (cause) {
    if (request === requestNumber)
      error.value = cause instanceof Error ? cause.message : '获取图片详情失败'
  } finally {
    if (request === requestNumber) loading.value = false
  }
}

watch(() => props.id, fetchPictureDetail, { immediate: true })

function doShare() {
  const href = router.resolve({ name: '图片详情', params: { id: props.id } }).href
  shareModalRef.value?.openModal(new URL(href, window.location.origin).href)
}

function doEdit() {
  if (!picture.value) return
  router.push({
    path: '/add_picture',
    query: { id: picture.value.id, spaceId: picture.value.spaceId },
  })
}

function doDelete() {
  const id = picture.value?.id
  if (!id) return
  Modal.confirm({
    title: '确认删除',
    content: '确定要删除这张图片吗？删除后无法恢复。',
    okText: '确认',
    cancelText: '取消',
    okType: 'danger',
    async onOk() {
      try {
        const res = await deletePicture({ id })
        if (res.data.code === 0) {
          message.success('删除成功')
          router.back()
        } else {
          message.error('删除失败：' + res.data.message)
        }
      } catch (cause) {
        message.error(cause instanceof Error ? cause.message : '删除失败')
      }
    },
  })
}
</script>

<style scoped>
#pictureDetailPage {
  max-width: 1480px;
  margin: 0 auto 24px;
  color: #1b2a3d;
}

.breadcrumb,
.author,
.image-caption,
.actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.breadcrumb {
  margin-bottom: 18px;
  color: #526477;
  font-size: 13px;
}

.breadcrumb a {
  color: #356997;
}
.breadcrumb > span {
  color: #98a9b9;
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(260px, 330px);
  align-items: start;
  gap: clamp(14px, 2vw, 26px);
}

.viewer,
.info-panel,
.state-panel {
  min-width: 0;
  margin: 0;
  overflow: hidden;
  border: 1px solid #dde4ec;
  border-radius: 16px;
  background: #fff;
}

.image-stage {
  display: grid;
  min-height: clamp(270px, 56vh, 590px);
  place-items: center;
  padding: clamp(12px, 2vw, 28px);
  background-color: #edf1f4;
  background-image:
    linear-gradient(45deg, #e7ebef 25%, transparent 25%, transparent 75%, #e7ebef 75%),
    linear-gradient(45deg, #e7ebef 25%, transparent 25%, transparent 75%, #e7ebef 75%);
  background-position:
    0 0,
    8px 8px;
  background-size: 16px 16px;
}

.image-stage :deep(.ant-image) {
  min-width: 0;
  max-width: 100%;
  line-height: 0;
}
.image-stage :deep(.ant-image-img) {
  display: block;
  width: auto;
  height: auto;
  max-width: 100%;
  max-height: 72vh;
  object-fit: contain;
}

figcaption {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 12px 16px;
  color: #506074;
  font-size: 13px;
}

.file-format {
  font-weight: 700;
  text-transform: uppercase;
}
.info-panel,
.state-panel {
  padding: clamp(18px, 2vw, 30px);
}
.info-panel {
  overflow-wrap: anywhere;
}
.category {
  color: #416c8a;
  font-size: 13px;
  font-weight: 600;
}
.publication-details {
  margin-top: 18px;
}
h1 {
  margin: 5px 0 14px;
  font-size: clamp(24px, 2.2vw, 34px);
  line-height: 1.24;
}
.author {
  color: #536579;
  font-size: 13px;
}
.author :deep(.ant-avatar) {
  flex-shrink: 0;
  background: #d7e2ed;
  color: #476378;
}
.description {
  margin: 20px 0 0;
  line-height: 1.75;
  white-space: pre-line;
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 0;
  margin: 16px 0 0;
  list-style: none;
}
.tags li {
  border-radius: 6px;
  padding: 3px 8px;
  color: #49657a;
  background: #edf3f7;
  font-size: 12px;
}

.file-info {
  margin: 22px 0;
  padding-top: 18px;
  border-top: 1px solid #e5ebf0;
}
h2 {
  margin: 0 0 12px;
  font-size: 15px;
}
dl {
  display: grid;
  gap: 8px;
  margin: 0;
  font-size: 13px;
}
dl > div {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
dt {
  color: #617286;
}
dd {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  font-variant-numeric: tabular-nums;
}
.swatch {
  width: 12px;
  height: 12px;
  border: 1px solid #0002;
  border-radius: 50%;
}
.actions {
  flex-wrap: wrap;
}
.actions :first-child {
  flex: 1 1 auto;
}
.manage-actions {
  margin-top: 10px;
}

@media (max-width: 900px) {
  .detail-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .image-stage {
    min-height: clamp(180px, 42vw, 400px);
  }
}
</style>
