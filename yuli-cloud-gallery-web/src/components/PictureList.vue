<template>
  <div class="picture-list">
    <div v-if="dataList.length > 0" class="picture-waterfall" :aria-busy="loading">
      <article
        v-for="picture in dataList"
        :key="picture.id ?? picture.url"
        class="picture-card"
        tabindex="0"
        @click="doClickPicture(picture)"
        @keydown.enter="doClickPicture(picture)"
      >
        <GalleryImage :picture="picture" class="picture-image" />
        <div class="picture-info">
          <strong class="picture-title">{{ picture.name ?? '未命名图片' }}</strong>
          <div class="picture-tags">
            <a-tag color="green">{{ picture.category ?? '默认' }}</a-tag>
            <a-tag v-for="tag in picture.tags" :key="tag">{{ tag }}</a-tag>
          </div>
        </div>
        <div v-if="showOp" class="picture-actions" @click.stop>
          <a-tooltip title="分享">
            <ShareAltOutlined @click="(e: MouseEvent) => doShare(picture, e)" />
          </a-tooltip>
          <a-tooltip v-if="!picture.spaceId && picture.reviewStatus === 1" title="以图搜图">
            <SearchOutlined @click="(e: MouseEvent) => doSearch(picture, e)" />
          </a-tooltip>
          <a-tooltip v-if="canEdit" title="编辑">
            <EditOutlined @click="(e: MouseEvent) => doEdit(picture, e)" />
          </a-tooltip>
          <a-tooltip v-if="canDelete" title="删除">
            <DeleteOutlined @click="(e: MouseEvent) => doDelete(picture, e)" />
          </a-tooltip>
        </div>
      </article>
    </div>
    <div v-else-if="loading" class="state-panel">
      <a-skeleton active :paragraph="{ rows: 6 }" />
    </div>
    <a-empty v-else class="state-panel" description="暂无图片" />
    <ShareModal ref="shareModalRef" :link="shareLink" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import GalleryImage from '@/components/GalleryImage.vue'
import { useRouter } from 'vue-router'
import {
  DeleteOutlined,
  EditOutlined,
  SearchOutlined,
  ShareAltOutlined,
} from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { deletePicture } from '@/services/api/pictureController.ts'
import ShareModal from '@/components/ShareModal.vue'

interface Props {
  dataList?: API.PictureVO[]
  loading?: boolean
  showOp?: boolean
  canEdit?: boolean
  canDelete?: boolean
  onReload?: () => void
}

const props = withDefaults(defineProps<Props>(), {
  dataList: () => [],
  loading: false,
  showOp: false,
  canEdit: false,
  canDelete: false,
})

const router = useRouter()
const shareModalRef = ref<InstanceType<typeof ShareModal> | null>(null)
const shareLink = ref('')

const doClickPicture = (picture: API.PictureVO) => {
  if (!picture.id) return
  router.push({
    path: `/picture/${picture.id}`,
  })
}

const doSearch = (picture: API.PictureVO, e: MouseEvent) => {
  e.stopPropagation()
  window.open(`/search_picture?pictureId=${picture.id}`)
}

const doEdit = (picture: API.PictureVO, e: MouseEvent) => {
  e.stopPropagation()
  router.push({
    path: '/add_picture',
    query: {
      id: picture.id,
      spaceId: picture.spaceId,
    },
  })
}

const doDelete = async (picture: API.PictureVO, e: MouseEvent) => {
  e.stopPropagation()
  const id = picture.id
  if (!id) return

  const res = await deletePicture({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    props.onReload?.()
  } else {
    message.error('删除失败')
  }
}

const doShare = (picture: API.PictureVO, e: MouseEvent) => {
  e.stopPropagation()
  shareLink.value = `${window.location.origin}/picture/${picture.id}`
  shareModalRef.value?.openModal(shareLink.value)
}
</script>

<style scoped>
.picture-list {
  width: 100%;
}

.picture-waterfall {
  column-count: 5;
  column-gap: 16px;
}

.picture-card {
  position: relative;
  display: inline-block;
  width: 100%;
  margin-bottom: 16px;
  overflow: hidden;
  vertical-align: top;
  background: #fff;
  border: 1px solid rgba(15, 23, 42, 0.07);
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.07);
  cursor: pointer;
  break-inside: avoid;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.picture-card:hover,
.picture-card:focus-visible {
  outline: none;
  transform: translateY(-3px);
  box-shadow: 0 14px 32px rgba(15, 23, 42, 0.13);
}

.picture-image {
  display: block;
  width: 100%;
  height: auto;
  background: #f1f5f9;
  object-fit: cover;
}

.picture-info {
  padding: 12px 12px 14px;
}

.picture-title {
  display: block;
  overflow: hidden;
  color: #172033;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 8px;
}

.picture-actions {
  display: flex;
  justify-content: space-around;
  padding: 9px 12px;
  color: #64748b;
  background: #f8fafc;
  border-top: 1px solid #eef2f7;
}

.picture-actions span {
  cursor: pointer;
}

.picture-actions span:hover {
  color: #1677ff;
}

.state-panel {
  padding: 64px 24px;
  background: #fff;
  border: 1px dashed #dbe4f0;
  border-radius: 16px;
}

@media (max-width: 1199px) {
  .picture-waterfall {
    column-count: 4;
  }
}

@media (max-width: 899px) {
  .picture-waterfall {
    column-count: 3;
  }
}

@media (max-width: 575px) {
  .picture-waterfall {
    column-count: 2;
    column-gap: 10px;
  }

  .picture-card {
    margin-bottom: 10px;
    border-radius: 10px;
  }

  .picture-info {
    padding: 9px 10px 11px;
  }
}
</style>
