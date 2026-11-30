<template>
  <div id="waterfall-demo">
    <!-- 标题 -->
    <h1 style="text-align: center; margin-bottom: 20px">虚拟瀑布流演示</h1>

    <!-- 控制栏 -->
    <div class="control-bar">
      <a-space :size="16">
        <a-select v-model:value="columnCount" style="width: 120px" placeholder="列数">
          <a-select-option :value="2">2 列</a-select-option>
          <a-select-option :value="3">3 列</a-select-option>
          <a-select-option :value="4">4 列</a-select-option>
          <a-select-option :value="5">5 列</a-select-option>
          <a-select-option :value="6">6 列</a-select-option>
        </a-select>

        <a-select v-model:value="gap" style="width: 120px" placeholder="间距">
          <a-select-option :value="8">8px</a-select-option>
          <a-select-option :value="12">12px</a-select-option>
          <a-select-option :value="16">16px</a-select-option>
          <a-select-option :value="20">20px</a-select-option>
          <a-select-option :value="24">24px</a-select-option>
        </a-select>

        <a-button type="primary" @click="loadMore">
          <template #icon>
            <PlusOutlined />
          </template>
          加载更多
        </a-button>

        <a-button @click="resetData">
          <template #icon>
            <RestOutlined />
          </template>
          重置数据
        </a-button>
      </a-space>
    </div>

    <!-- 统计信息 -->
    <div class="stats-bar">
      <a-statistic title="图片总数" :value="dataList.length" />
      <a-statistic title="已加载页数" :value="currentPage" />
      <a-statistic title="容器高度" :value="containerHeight" suffix="px" />
    </div>

    <!-- 虚拟瀑布流组件 -->
    <div class="waterfall-container">
      <VirtualWaterfall
        :data="dataList"
        :column-count="columnCount"
        :gap="gap"
        :container-height="containerHeight"
        :image-width="imageWidth"
        @item-click="handleItemClick"
        @scroll-end="handleScrollEnd"
      >
        <!-- 自定义模板 -->
        <template #default="{ item, sizes }">
          <div class="custom-card">
            <GalleryImage
              :picture="item"
              :sizes="sizes"
              class="waterfall-img"
              :style="{ height: item.displayHeight + 'px' }"
            />
            <div class="card-info">
              <a :href="`/picture/${item.id}`" target="_blank" class="card-title">
                {{ item.name }}
              </a>
              <div class="card-tags">
                <a-tag v-for="tag in (item.tags as string[])?.slice(0, 3)" :key="tag" size="small">
                  {{ tag }}
                </a-tag>
              </div>
            </div>
          </div>
        </template>
      </VirtualWaterfall>
    </div>

    <!-- 加载提示 -->
    <div v-if="loading" class="loading-more">
      <a-spin tip="加载中..." />
    </div>

    <!-- 图片详情弹窗 -->
    <a-modal v-model:open="showDetailModal" title="图片详情" :footer="null" width="800px">
      <div v-if="selectedPicture" class="detail-content">
        <img :src="selectedPicture.url" :alt="selectedPicture.name" class="detail-img" />
        <div class="detail-info">
          <h2>{{ selectedPicture.name }}</h2>
          <p class="detail-desc">{{ selectedPicture.introduction }}</p>
          <div class="detail-meta">
            <span>分类：{{ selectedPicture.category }}</span>
            <span>标签：{{ (selectedPicture.tags as string[])?.join(', ') }}</span>
          </div>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { PlusOutlined, RestOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import VirtualWaterfall from '@/components/VirtualWaterfall.vue'
import GalleryImage from '@/components/GalleryImage.vue'
import type { WaterfallItemData } from '@/components/VirtualWaterfall.vue'
import {listPictureVoPageCache } from '@/services/api/pictureController.ts'

// 瀑布流配置
const columnCount = ref(4)
const gap = ref(16)
const containerHeight = ref(700)
const imageWidth = ref(260)

// 数据列表
const dataList = ref<WaterfallItemData[]>([])
const currentPage = ref(1)
const loading = ref(false)

// 弹窗状态
const showDetailModal = ref(false)
const selectedPicture = ref<API.PictureVO | null>(null)

// 搜索参数
const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 20,
  sortField: 'createTime',
  sortOrder: 'descend',
})

// 加载数据
const fetchData = async (page: number = 1, append: boolean = false) => {
  loading.value = true

  searchParams.current = page
  const res = await listPictureVoPageCache({ pictureQueryRequest: searchParams })

  if (res.data.code === 0 && res.data.data) {
    const records = res.data.data.records ?? []

    // 为每个图片计算显示高度（模拟不同高度）
    const processedData: WaterfallItemData[] = records.map((item) => ({
      ...item,
      displayHeight: Math.floor(Math.random() * 200) + 150, // 150-350px 随机高度
    }))

    if (append) {
      dataList.value = [...dataList.value, ...processedData]
    } else {
      dataList.value = processedData
    }

    currentPage.value = page

    if (records.length === 0) {
      message.info('没有更多数据了')
    }
  } else {
    message.error('获取数据失败：' + res.data.message)
  }

  loading.value = false
}

// 加载更多
const loadMore = () => {
  fetchData(currentPage.value + 1, true)
}

// 重置数据
const resetData = () => {
  currentPage.value = 1
  dataList.value = []
  fetchData(1, false)
}

// 滚动到底部触发
const handleScrollEnd = () => {
  if (!loading.value) {
    loadMore()
  }
}

// 点击图片
const handleItemClick = (item: WaterfallItemData) => {
  selectedPicture.value = item as API.PictureVO
  showDetailModal.value = true
}

// 页面加载
onMounted(() => {
  fetchData(1, false)
})
</script>

<style scoped>
#waterfall-demo {
  padding: 20px;
  max-width: 1400px;
  margin: 0 auto;
}

.control-bar {
  margin-bottom: 16px;
  padding: 16px;
  background: #f5f5f5;
  border-radius: 8px;
}

.stats-bar {
  display: flex;
  gap: 40px;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.waterfall-container {
  background: #f5f5f5;
  border-radius: 8px;
  padding: 16px;
}

.custom-card {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: all 0.3s ease;
}

.custom-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.waterfall-img {
  width: 100%;
  object-fit: cover;
}

.card-info {
  padding: 12px;
}

.card-title {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #1f1f1f;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-decoration: none;
}

.card-title:hover {
  color: #1890ff;
}

.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.loading-more {
  text-align: center;
  padding: 20px;
}

.detail-content {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.detail-img {
  max-width: 100%;
  max-height: 500px;
  border-radius: 8px;
  object-fit: contain;
}

.detail-info {
  margin-top: 16px;
  text-align: center;
}

.detail-desc {
  color: #666;
  margin: 8px 0;
}

.detail-meta {
  display: flex;
  gap: 20px;
  justify-content: center;
  color: #999;
  font-size: 14px;
}
</style>
