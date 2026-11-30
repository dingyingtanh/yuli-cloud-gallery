<script setup lang="ts">
import { computed, h, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  BarChartOutlined,
  DeleteOutlined,
  EditOutlined,
  EyeOutlined,
  PlusOutlined,
  ShareAltOutlined,
  TeamOutlined,
} from '@ant-design/icons-vue'
import VirtualWaterfall, { type WaterfallItem } from '@/components/VirtualWaterfall.vue'
import GalleryImage from '@/components/GalleryImage.vue'
import ShareModal from '@/components/ShareModal.vue'
import PictureSearchForm from '@/components/PictureSearchForm.vue'
import BatchEditPictureModal from '@/components/BatchEditPictureModal.vue'
import { getSpaceVoById } from '@/services/api/spaceController.ts'
import {
  deletePicture,
  listPicturePageForUser,
  searchPictureByColor,
} from '@/services/api/pictureController.ts'
import { formatSize } from '@/utils'
import { ColorPicker } from 'vue3-colorpicker'
import 'vue3-colorpicker/style.css'
import { SPACE_PERMISSION_ENUM, SPACE_TYPE_ENUM, SPACE_TYPE_MAP } from '@/constants/space.ts'

interface BatchEditPictureModalExpose {
  openModal: () => void
}

const DEFAULT_PAGE = 1
const DEFAULT_PAGE_SIZE = 12
const CARD_COLUMN_COUNT = 4

const props = defineProps<{
  id: string | number
}>()

const router = useRouter()
const spaceId = computed(() => String(props.id))
const space = ref<API.SpaceVO>({})
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(false)
const colorSearchActive = ref(false)
const colorPickerKey = ref(0)
const shareModalRef = ref<InstanceType<typeof ShareModal> | null>(null)
const batchEditPictureModalRef = ref<BatchEditPictureModalExpose | null>(null)

const searchParams = ref<API.PictureQueryRequest>({
  current: DEFAULT_PAGE,
  pageSize: DEFAULT_PAGE_SIZE,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const selectedIds = ref<string[]>([])
const listError = ref('')
let listVersion = 0
let spaceVersion = 0

const fetchSpaceDetail = async () => {
  const version = ++spaceVersion
  try {
    const { data } = await getSpaceVoById({ id: spaceId.value })
    if (version !== spaceVersion) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '空间不可用')
    space.value = data.data
  } catch (error) {
    if (version === spaceVersion) message.error(error instanceof Error ? error.message : '获取空间详情失败')
  }
}

const fetchData = async () => {
  const version = ++listVersion
  selectedIds.value = []
  loading.value = true
  listError.value = ''
  dataList.value = []
  try {
    const { data } = await listPicturePageForUser({
      pictureQueryRequest: { ...searchParams.value, spaceId: spaceId.value },
    })
    if (version !== listVersion) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '空间图片加载失败')
    dataList.value = data.data.records ?? []
    total.value = Number(data.data.total ?? 0)
  } catch (error) {
    if (version === listVersion) listError.value = error instanceof Error ? error.message : '空间图片加载失败'
  } finally {
    if (version === listVersion) loading.value = false
  }
}

const handleItemClick = (item: WaterfallItem) => {
  if (item.id) void router.push(`/picture/${item.id}`)
}

const doEdit = (item: WaterfallItem, event: Event) => {
  event.stopPropagation()
  void router.push({
    path: '/add_picture',
    query: { id: item.id, spaceId: spaceId.value },
  })
}

const doDelete = async (item: API.PictureVO) => {
  if (!item.id) return
  const res = await deletePicture({ id: item.id })
  if (res.data.code === 0) {
    message.success('删除成功')
    if (dataList.value.length === 1 && (searchParams.value.current ?? DEFAULT_PAGE) > 1) {
      searchParams.value.current = (searchParams.value.current ?? DEFAULT_PAGE) - 1
    }
    await fetchData()
  } else {
    message.error('删除失败，' + res.data.message)
  }
}

const doShare = (item: WaterfallItem, event: Event) => {
  event.stopPropagation()
  if (item.id) {
    shareModalRef.value?.openModal(`${window.location.origin}/picture/${item.id}`)
  }
}

const onColorChange = async (color: string) => {
  if (!color) {
    colorSearchActive.value = false
    searchParams.value.current = DEFAULT_PAGE
    await fetchData()
    return
  }
  const version = ++listVersion
  selectedIds.value = []
  listError.value = ''
  loading.value = true
  try {
    const res = await searchPictureByColor({ picColor: color, spaceId: spaceId.value })
    if (version !== listVersion) return
    if (res.data.code === 0 && res.data.data) {
      colorSearchActive.value = true
      dataList.value = res.data.data
      total.value = dataList.value.length
      searchParams.value.current = DEFAULT_PAGE
    } else {
      message.error('颜色搜索失败，' + res.data.message)
    }
  } catch (error: unknown) {
    const errorMessage = error instanceof Error ? error.message : '未知错误'
    if (version === listVersion) message.error('颜色搜索失败：' + errorMessage)
  } finally {
    if (version === listVersion) loading.value = false
  }
}

const onPageChange = (page: number, pageSize: number) => {
  if (colorSearchActive.value) return
  searchParams.value.current = page
  searchParams.value.pageSize = pageSize
  void fetchData()
}

const onSearch = (newSearchParams: API.PictureQueryRequest) => {
  colorSearchActive.value = false
  colorPickerKey.value += 1
  searchParams.value = {
    ...searchParams.value,
    ...newSearchParams,
    current: DEFAULT_PAGE,
  }
  void fetchData()
}

const onBatchEditPictureSuccess = () => void fetchData()
const doBatchEdit = () => batchEditPictureModalRef.value?.openModal()

const createPermissionChecker = (permission: string) =>
  computed(() => space.value.permissionList?.includes(permission) ?? false)

const canManageSpaceUser = createPermissionChecker(SPACE_PERMISSION_ENUM.SPACE_USER_MANAGE)
const canUploadPicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_UPLOAD)
const canEditPicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_EDIT)
const canDeletePicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_DELETE)

watch(spaceId, () => {
  space.value = {}
  total.value = 0
  searchParams.value.current = DEFAULT_PAGE
  colorSearchActive.value = false
  colorPickerKey.value += 1
  void Promise.all([fetchSpaceDetail(), fetchData()])
}, { immediate: true })
</script>

<template>
  <main id="spaceDetailPage">
    <header class="space-header">
      <div class="space-heading">
        <span class="space-type">
          {{
            space.spaceType === undefined || space.spaceType === null
              ? '图片空间'
              : SPACE_TYPE_MAP[space.spaceType]
          }}
        </span>
        <h1>{{ space.spaceName || '图片空间' }}</h1>
        <p>集中管理、检索和协作处理空间内的图片素材</p>
      </div>
      <div class="header-actions">
        <a-button
          v-if="canUploadPicture"
          type="primary"
          :icon="h(PlusOutlined)"
          @click="router.push(`/add_picture?spaceId=${spaceId}`)"
        >
          创建图片
        </a-button>
        <a-button
          v-if="canManageSpaceUser && space.spaceType === SPACE_TYPE_ENUM.TEAM"
          :icon="h(TeamOutlined)"
          @click="router.push(`/spaceUserManage/${spaceId}`)"
        >
          成员管理
        </a-button>
        <a-button
          v-if="canManageSpaceUser"
          :icon="h(BarChartOutlined)"
          @click="router.push(`/space_analyze?spaceId=${spaceId}`)"
        >
          空间分析
        </a-button>
        <a-button v-if="canEditPicture" :disabled="!selectedIds.length || loading" :icon="h(EditOutlined)" @click="doBatchEdit">
          批量编辑（{{ selectedIds.length }}）
        </a-button>
        <a-tooltip
          :title="`占用空间 ${formatSize(space.totalSize)} / ${formatSize(space.maxSize)}`"
        >
          <a-progress
            type="circle"
            :percent="
              space.maxSize
                ? Number((((space.totalSize ?? 0) * 100) / space.maxSize).toFixed(1))
                : 0
            "
            :size="44"
          />
        </a-tooltip>
      </div>
    </header>

    <section class="search-panel" aria-label="图片搜索">
      <div class="section-heading">
        <div>
          <h2>筛选图片</h2>
          <p>可组合多个条件精确定位空间图片</p>
        </div>
      </div>
      <PictureSearchForm :on-search="onSearch" />
      <div class="color-search">
        <span class="color-label">颜色搜索</span>
        <ColorPicker :key="colorPickerKey" format="hex" @pure-color-change="onColorChange" />
        <span class="color-tip">选择主色调查找相似颜色图片</span>
      </div>
    </section>

    <section class="picture-section" aria-labelledby="picture-list-title">
      <div class="list-heading">
        <div>
          <h2 id="picture-list-title">空间图片</h2>
          <span>共 {{ total }} 张图片</span>
        </div>
        <span v-if="colorSearchActive" class="color-result-tip">当前为颜色搜索结果</span>
      </div>

      <a-alert v-if="listError" type="error" :message="listError">
        <template #action><a-button size="small" @click="fetchData">重新加载</a-button></template>
      </a-alert>
      <a-spin v-else :spinning="loading" tip="加载中...">
        <VirtualWaterfall
          :data="dataList"
          :column-count="CARD_COLUMN_COUNT"
          :gap="18"
          :loading="loading"
          @item-click="handleItemClick"
        >
          <template #default="{ item, sizes, aspectRatio }">
            <div class="picture-card">
              <div class="picture-cover" :style="{ aspectRatio }">
                <GalleryImage :picture="item" :sizes="sizes" />
              </div>
              <div class="picture-info">
                <h3 :title="item.name">{{ item.name || '未命名图片' }}</h3>
                <div class="picture-tags">
                  <a-tag color="blue">{{ item.category || '默认分类' }}</a-tag>
                  <a-tag v-for="tag in item.tags?.slice(0, 2)" :key="tag">{{ tag }}</a-tag>
                </div>
              </div>
              <div class="picture-actions" @click.stop>
                <label v-if="canEditPicture && item.id">
                  <input v-model="selectedIds" type="checkbox" :value="String(item.id)" />
                  选择
                </label>
                <a-button type="text" size="small" @click="handleItemClick(item)">
                  <EyeOutlined />查看
                </a-button>
                <a-button type="text" size="small" @click="doShare(item, $event)">
                  <ShareAltOutlined />分享
                </a-button>
                <a-button
                  v-if="canEditPicture"
                  type="text"
                  size="small"
                  @click="doEdit(item, $event)"
                >
                  <EditOutlined />编辑
                </a-button>
                <a-popconfirm
                  v-if="canDeletePicture"
                  title="确定删除该图片？"
                  ok-text="确认"
                  cancel-text="取消"
                  @confirm="doDelete(item)"
                >
                  <a-button type="text" size="small" danger><DeleteOutlined />删除</a-button>
                </a-popconfirm>
              </div>
            </div>
          </template>
        </VirtualWaterfall>
      </a-spin>

      <div v-if="!colorSearchActive && total > 0" class="pagination-wrap">
        <a-pagination
          :current="searchParams.current"
          :page-size="searchParams.pageSize"
          :total="total"
          :page-size-options="['12', '24', '48']"
          show-size-changer
          :show-total="(count: number) => `共 ${count} 张图片`"
          @change="onPageChange"
          @show-size-change="onPageChange"
        />
      </div>
    </section>

    <ShareModal ref="shareModalRef" title="分享图片" link="" />
    <BatchEditPictureModal
      ref="batchEditPictureModalRef"
      :space-id="spaceId"
      :key="spaceId"
      :picture-ids="selectedIds"
      :on-success="onBatchEditPictureSuccess"
    />
  </main>
</template>

<style scoped>
#spaceDetailPage {
  max-width: 1480px;
  margin: 0 auto 32px;
}

.space-header,
.search-panel,
.picture-section {
  background: #fff;
  border: 1px solid #e8edf5;
  border-radius: 16px;
}

.space-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 24px 28px;
  background: linear-gradient(135deg, #f8fbff 0%, #f7f5ff 100%);
}

.space-type {
  color: #1677ff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.space-heading h1 {
  margin: 4px 0 6px;
  color: #172033;
  font-size: 28px;
  line-height: 1.3;
}

.space-heading p,
.section-heading p {
  margin: 0;
  color: #7b879b;
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
}

.search-panel,
.picture-section {
  margin-top: 18px;
  padding: 22px 24px;
}

.section-heading,
.list-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.section-heading h2,
.list-heading h2 {
  margin: 0;
  color: #253047;
  font-size: 18px;
}

.section-heading p {
  margin-top: 4px;
  font-size: 13px;
}

.color-search {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding-top: 16px;
  border-top: 1px solid #f0f2f5;
}

.color-label {
  color: #334155;
  font-size: 14px;
}

.color-tip,
.list-heading span,
.color-result-tip {
  color: #8b96a8;
  font-size: 13px;
}

.list-heading {
  margin-bottom: 18px;
}

.list-heading > div {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.color-result-tip {
  padding: 4px 10px;
  color: #1677ff;
  background: #eaf3ff;
  border-radius: 999px;
}

.picture-card {
  overflow: hidden;
  background: #fff;
}

.picture-cover {
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: #f1f5f9;
}

.picture-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.picture-info {
  padding: 12px 14px 10px;
}

.picture-info h3 {
  margin: 0 0 9px;
  overflow: hidden;
  color: #253047;
  font-size: 15px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-tags {
  display: flex;
  min-height: 22px;
  overflow: hidden;
  gap: 4px;
}

.picture-tags :deep(.ant-tag) {
  margin-inline-end: 0;
}

.picture-actions {
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 7px 6px;
  border-top: 1px solid #f0f2f5;
}

.picture-actions :deep(.ant-btn) {
  padding-inline: 7px;
  color: #5f6b7d;
  font-size: 12px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
  padding-top: 18px;
  border-top: 1px solid #f0f2f5;
}

:deep(.picture-search-form .ant-form) {
  row-gap: 0;
}

:deep(.picture-search-form .ant-form-item) {
  margin-right: 16px;
}

@media (max-width: 991px) {
  .space-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .header-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 575px) {
  .space-header,
  .search-panel,
  .picture-section {
    padding: 18px 14px;
    border-radius: 12px;
  }

  .space-heading h1 {
    font-size: 24px;
  }

  .color-search {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .color-tip {
    width: 100%;
  }

  .picture-actions {
    flex-wrap: wrap;
    justify-content: flex-start;
  }

  .pagination-wrap {
    justify-content: center;
    overflow-x: auto;
  }
}
</style>
