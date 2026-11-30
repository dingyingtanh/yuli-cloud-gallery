<template>
  <div id="homePage">
    <section class="gallery-cover" aria-labelledby="gallery-heading">
      <div class="cover-content">
        <h1 id="gallery-heading">探索公共图库</h1>
        <form class="search-bar" role="search" @submit.prevent="applySearch">
          <SearchOutlined aria-hidden="true" />
          <input
            v-model="searchDraft"
            type="search"
            aria-label="搜索图片名称或简介"
            placeholder="搜索图片名称或简介"
          />
          <button type="submit">搜索</button>
        </form>
      </div>
    </section>

    <section class="collection" aria-labelledby="collection-heading">
      <header class="collection-header">
        <div class="collection-title">
          <h2 id="collection-heading">{{ hasFilters ? '搜索结果' : '最新图片' }}</h2>
          <span v-if="total !== undefined" class="result-count"
            >{{ total.toLocaleString() }} 张</span
          >
        </div>
        <div class="collection-actions">
          <button type="button" class="reset-button" :disabled="loading" @click="refreshResults">
            <ReloadOutlined /> 刷新图片
          </button>
          <button v-if="hasFilters" class="reset-button" type="button" @click="clearFilters">
            <UndoOutlined /> 清除筛选
          </button>
          <RouterLink v-if="userStore.loginUser.id" to="/add_picture" class="mobile-upload">
            <UploadOutlined /> 上传图片
          </RouterLink>
        </div>
      </header>

      <div class="filter-panel">
        <a-tabs :active-key="selectedCategory" @change="changeCategory" @tab-click="onTabClick">
          <a-tab-pane key="" tab="全部分类" />
          <a-tab-pane v-for="category in visibleCategories" :key="category" :tab="category" />
        </a-tabs>
        <form class="custom-filter" @submit.prevent="applyCustomFilter">
          <label>分类 <input v-model="categoryDraft" placeholder="输入分类名称" /></label>
          <label>标签 <input v-model="tagDraft" placeholder="追加一个标签" /></label>
          <a-button html-type="submit">应用筛选</a-button>
        </form>
        <div v-if="visibleTags.length" class="tag-bar" role="group" aria-label="按标签筛选">
          <span class="filter-label"><TagOutlined /> 标签</span>
          <button
            v-for="tag in visibleTags"
            :key="tag"
            type="button"
            class="tag-button"
            :aria-pressed="selectedTags.includes(tag)"
            @click="toggleTag(tag)"
          >
            {{ tag }}
          </button>
        </div>
      </div>

      <VirtualWaterfall
        v-if="!errorText || dataList.length"
        :data="dataList"
        :column-count="5"
        :gap="16"
        :loading="loading"
        @item-click="handleItemClick"
        @scroll-end="loadMore"
      />
      <div v-if="errorText" class="list-status" role="status">
        {{ errorText }}
        <a-button size="small" @click="retryPage">重新加载</a-button>
      </div>
      <div v-else-if="loading && dataList.length" class="list-status">
        <a-spin size="small" /> 正在加载更多图片
      </div>
      <div v-else-if="isOver && dataList.length" class="list-status">已显示全部图片</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ReloadOutlined,
  SearchOutlined,
  TagOutlined,
  UndoOutlined,
  UploadOutlined,
} from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import VirtualWaterfall, { type WaterfallItem } from '@/components/VirtualWaterfall.vue'
import { listPictureTagCategory, listPicturePageForUser } from '@/services/api/pictureController'
import { useLonginUserStore } from '@/stores/useLonginUserStore'

const router = useRouter()
const userStore = useLonginUserStore()
const route = useRoute()
const categoryList = ref<string[]>([])
const tagList = ref<string[]>([])
// 旧链接用 category=all 表示全部。新链接用 categoryName 保留每一个真实分类名。
const selectedCategory = computed(() => {
  if (typeof route.query.categoryName === 'string') return route.query.categoryName
  const legacy = route.query.category
  return typeof legacy === 'string' && legacy !== 'all' ? legacy : ''
})
// 兼容旧链接的逗号分隔标签。新链接使用重复的 tag 参数，保留标签中的标点。
const selectedTags = computed(() => {
  const value = route.query.tag
  if (value == null) return String(route.query.tags || '').split(',').filter(Boolean)
  return (Array.isArray(value) ? value : [value]).filter((tag): tag is string => !!tag)
})
const visibleTags = computed(() => [...new Set([...tagList.value, ...selectedTags.value])])
const visibleCategories = computed(() => !selectedCategory.value
  ? categoryList.value : [...new Set([...categoryList.value, selectedCategory.value])])
const categoryDraft = ref('')
const tagDraft = ref('')
const searchText = computed(() => String(route.query.searchText || ''))
const hasFilters = computed(
  () => !!searchText.value || !!selectedCategory.value || !!selectedTags.value.length,
)
const searchDraft = ref('')
const dataList = ref<API.PictureVO[]>([])
const total = ref<number>()
const loading = ref(true)
const isOver = ref(false)
const errorText = ref('')
let nextPage = 1
let searchVersion = 0

function setFilters(changes: Record<string, string | string[] | undefined>) {
  return router.replace({ query: { ...route.query, current: undefined, ...changes } })
}

function applySearch() {
  searchDraft.value = searchDraft.value.trim()
  return setFilters({ searchText: searchDraft.value || undefined })
}

function changeCategory(category: string | number) {
  return setFilters({ category: undefined, categoryName: String(category) || undefined })
}

function onTabClick(category: string | number) {
  if (category === selectedCategory.value && !loading.value) refreshResults()
}

function toggleTag(tag: string) {
  const current = selectedTags.value
  const tags = current.includes(tag) ? current.filter((item) => item !== tag) : [...current, tag]
  return setFilters({ tags: undefined, tag: tags.length ? tags : undefined })
}

function applyCustomFilter() {
  const tag = tagDraft.value.trim()
  const tags = tag ? [...new Set([...selectedTags.value, tag])] : selectedTags.value
  tagDraft.value = ''
  return setFilters({ category: undefined, categoryName: categoryDraft.value.trim() || undefined,
    tags: undefined, tag: tags.length ? tags : undefined })
}

function clearFilters() {
  searchDraft.value = ''
  tagDraft.value = ''
  return setFilters({ category: undefined, categoryName: undefined, tags: undefined, tag: undefined, searchText: undefined })
}

function positiveInteger(value: unknown, fallback: number) {
  const n = Number(value)
  return Number.isSafeInteger(n) && n > 0 ? n : fallback
}

async function fetchPage() {
  const version = searchVersion
  const page = nextPage
  const pageSize = Math.min(20, positiveInteger(route.query.pageSize, 20))
  loading.value = true
  errorText.value = ''
  try {
    const { data } = await listPicturePageForUser({
      pictureQueryRequest: {
        current: page,
        pageSize,
        sortField: 'createTime',
        sortOrder: 'desc',
        nullSpaceId: true,
        searchText: searchText.value || undefined,
        category: selectedCategory.value || undefined,
        tags: selectedTags.value,
      },
    })
    if (version !== searchVersion) return
    if (data.code !== 0 || !data.data) throw new Error()
    const records = data.data.records ?? []
    dataList.value = dataList.value.concat(records)
    total.value = data.data.total
    nextPage = page + 1
    isOver.value =
      records.length < pageSize || (total.value !== undefined && page * pageSize >= total.value)
  } catch {
    if (version === searchVersion) errorText.value = '图片加载失败，请重试'
  } finally {
    if (version === searchVersion) loading.value = false
  }
}

function retryPage() {
  if (!loading.value) void fetchPage()
}

function loadMore() {
  if (!loading.value && !isOver.value && !errorText.value) void fetchPage()
}

function handleItemClick(item: WaterfallItem) {
  if (item.id) void router.push(`/picture/${item.id}`)
}

function resetResults() {
  searchVersion++
  dataList.value = []
  total.value = undefined
  nextPage = positiveInteger(route.query.current, 1)
  isOver.value = false
  void fetchPage()
}

function refreshResults() {
  if (route.query.current !== undefined) {
    void setFilters({})
    return
  }
  resetResults()
}

watch(
  () => route.fullPath,
  () => {
    if (route.path === '/') {
      categoryDraft.value = selectedCategory.value
      searchDraft.value = searchText.value
      resetResults()
    }
  },
  { immediate: true },
)

onMounted(async () => {
  try {
    const { data } = await listPictureTagCategory()
    if (data.code !== 0 || !data.data) throw new Error()
    tagList.value = data.data.tagList ?? []
    categoryList.value = data.data.categoryList ?? []
  } catch {
    message.warning('暂时无法加载分类和标签，仍可搜索图片')
  }
})
</script>

<style scoped>
.custom-filter { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 12px; margin: 12px 0; }
.custom-filter input { border: 1px solid #a8bec5; padding: 4px 8px; border-radius: 4px; }
#homePage {
  max-width: 1560px;
  margin: 0 auto 24px;
}
.gallery-cover {
  display: flex;
  align-items: center;
  min-height: clamp(195px, 18vw, 270px);
  padding: 36px clamp(22px, 4vw, 62px);
  overflow: hidden;
  color: white;
  background: #123e50 url('@/assets/gallery-cover.webp') center 53% / cover;
  border-radius: 18px;
}
.cover-content {
  width: min(100%, 480px);
}
h1 {
  margin: 0 0 24px;
  color: white;
  font-family: 'Noto Serif SC', 'Songti SC', SimSun, serif;
  font-size: clamp(34px, 3.5vw, 54px);
  font-weight: 600;
  letter-spacing: 0.06em;
  line-height: 1.2;
}
.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 5px 5px 15px;
  color: #536b76;
  background: white;
  border-radius: 9px;
}
.search-bar:focus-within {
  outline: 3px solid #98cfee;
  outline-offset: 2px;
}
.search-bar input {
  flex: 1;
  width: 0;
  min-width: 0;
  border: 0;
  outline: 0;
  color: #172f3b;
  font: inherit;
}
.search-bar button {
  padding: 8px 20px;
  border: 0;
  border-radius: 6px;
  background: #15495d;
  color: white;
  font-weight: 600;
  cursor: pointer;
}
.search-bar button:hover {
  background: #1e5c72;
}
.collection {
  margin-top: 28px;
}
.collection-header,
.collection-title,
.tag-bar,
.filter-label,
.list-status {
  display: flex;
  align-items: center;
}
.collection-header {
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 10px;
}
.collection-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.mobile-upload {
  display: none;
}
@media (max-width: 900px) {
  .mobile-upload {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 6px 10px;
    border: 1px solid #c6d7df;
    border-radius: 7px;
    color: #215268;
    background: white;
  }
}
.collection-title {
  gap: 12px;
}
h2 {
  margin: 0;
  color: #172f3b;
  font-size: 23px;
  line-height: 1.4;
}
.result-count,
.list-status {
  color: #526674;
  font-size: 13px;
}
.result-count {
  padding-left: 12px;
  border-left: 1px solid #c5cfd5;
  font-variant-numeric: tabular-nums;
}
.reset-button,
.tag-button {
  border: 0;
  cursor: pointer;
  font: inherit;
}
.reset-button {
  padding: 7px 0 7px 8px;
  color: #245b70;
  background: transparent;
}
.filter-panel {
  margin: 4px 0 20px;
}
.filter-panel :deep(.ant-tabs-nav) {
  margin-bottom: 0;
}
.filter-panel :deep(.ant-tabs-tab) {
  padding-block: 11px;
}
.filter-panel :deep(.ant-tabs-tab-active .ant-tabs-tab-btn) {
  color: #155266;
}
.filter-panel :deep(.ant-tabs-ink-bar) {
  background: #155266;
}
.tag-bar {
  flex-wrap: wrap;
  gap: 6px 8px;
  margin-top: 12px;
}
.filter-label {
  gap: 5px;
  margin-right: 3px;
  color: #536876;
  font-size: 13px;
}
.tag-button {
  padding: 3px 11px;
  border-radius: 16px;
  background: #e9eff3;
  color: #485e68;
  font-size: 13px;
}
.tag-button:hover {
  background: #d8e7ed;
}
.tag-button[aria-pressed='true'] {
  color: white;
  background: #22586b;
}
.list-status {
  justify-content: center;
  gap: 10px;
  padding: 24px;
}
@media (max-width: 575px) {
  .gallery-cover {
    min-height: 175px;
    padding: 24px 18px;
    border-radius: 13px;
    background-position: 58% center;
  }
  .collection {
    margin-top: 20px;
  }
  h1 {
    font-size: 34px;
  }
  h2 {
    font-size: 20px;
  }
  .tag-bar {
    gap: 5px;
  }
}
</style>
