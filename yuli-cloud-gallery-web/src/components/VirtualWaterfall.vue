<template>
  <section ref="containerRef" class="virtual-waterfall" :aria-busy="loading">
    <div v-if="data.length > 0" class="waterfall-grid" :style="gridStyle">
      <article
        v-for="item in positionedItems"
        :key="item.id"
        class="waterfall-item"
        tabindex="0"
        @click="handleItemClick(item.data)"
        @keydown.enter.self="handleItemClick(item.data)"
      >
        <slot :item="item.data" :sizes="imageSizes" :aspect-ratio="item.aspectRatio">
          <div class="waterfall-card">
            <div class="image-wrap" :style="{ aspectRatio: item.aspectRatio }">
              <GalleryImage :picture="item.data" :sizes="imageSizes" class="waterfall-image" />
            </div>
            <div class="waterfall-info">
              <strong class="waterfall-title">{{ item.data.name ?? '未命名图片' }}</strong>
              <div v-if="item.data.category || item.data.tags?.length" class="waterfall-tags">
                <span v-if="item.data.category" class="waterfall-category">{{
                  item.data.category
                }}</span>
                <span v-for="tag in item.data.tags?.slice(0, 2)" :key="tag" class="waterfall-tag">
                  {{ tag }}
                </span>
              </div>
            </div>
          </div>
        </slot>
      </article>
    </div>

    <div v-else-if="loading" class="state-panel" aria-live="polite">
      <a-skeleton active :paragraph="{ rows: 6 }" />
    </div>
    <a-empty v-else class="state-panel" description="暂无符合条件的图片" />
    <div ref="sentinelRef" class="scroll-sentinel" aria-hidden="true" />
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import GalleryImage from '@/components/GalleryImage.vue'

const DEFAULT_ASPECT_RATIO = '4 / 3'
const MOBILE_BREAKPOINT = 576
const TABLET_BREAKPOINT = 900
const DESKTOP_BREAKPOINT = 1280

export interface WaterfallItem {
  id?: number
  thumbnailUrl?: string
  url?: string
  name?: string
  height?: number
  width?: number
  picHeight?: number
  picWidth?: number
  category?: string
  tags?: string[]
  [key: string]: unknown
}

export type WaterfallItemData = WaterfallItem

interface PositionedItem {
  id: string
  aspectRatio: string
  data: WaterfallItem
}

interface Props {
  data: WaterfallItem[]
  columnCount?: number
  gap?: number
  imageWidth?: number
  containerHeight?: number
  loading?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  columnCount: 5,
  gap: 18,
  imageWidth: 260,
  containerHeight: 0,
  loading: false,
})

const emit = defineEmits<{
  itemClick: [data: WaterfallItem]
  scrollEnd: []
}>()

const containerRef = ref<HTMLElement | null>(null)
const sentinelRef = ref<HTMLElement | null>(null)
const containerWidth = ref(0)
let resizeObserver: ResizeObserver | undefined
let intersectionObserver: IntersectionObserver | undefined

const responsiveColumnCount = computed(() => {
  if (containerWidth.value < MOBILE_BREAKPOINT) return Math.min(2, props.columnCount)
  if (containerWidth.value < TABLET_BREAKPOINT) return Math.min(3, props.columnCount)
  if (containerWidth.value < DESKTOP_BREAKPOINT) return Math.min(4, props.columnCount)
  return props.columnCount
})

const gridGap = computed(() =>
  containerWidth.value < MOBILE_BREAKPOINT ? Math.min(props.gap, 10) : props.gap,
)
const gridStyle = computed(() => ({
  columnCount: responsiveColumnCount.value,
  columnGap: `${gridGap.value}px`,
  '--card-gap': `${gridGap.value}px`,
}))

const imageSizes = computed(() => {
  if (!containerWidth.value) return undefined
  const columns = responsiveColumnCount.value
  const width = (containerWidth.value - (columns - 1) * gridGap.value) / columns
  return `auto, ${Math.ceil(width)}px`
})

const positionedItems = computed<PositionedItem[]>(() =>
  props.data.map((item, index) => {
    const width = item.picWidth ?? item.width
    const height = item.picHeight ?? item.height
    return {
      id: String(item.id ?? `${item.url ?? 'picture'}-${index}`),
      aspectRatio: width && height ? `${width} / ${height}` : DEFAULT_ASPECT_RATIO,
      data: item,
    }
  }),
)

const handleItemClick = (item: WaterfallItem) => emit('itemClick', item)

const observeSentinel = () => {
  intersectionObserver?.disconnect()
  if (!sentinelRef.value) return
  intersectionObserver = new IntersectionObserver(
    ([entry]) => {
      if (entry?.isIntersecting && props.data.length > 0 && !props.loading) {
        emit('scrollEnd')
      }
    },
    { rootMargin: '240px 0px' },
  )
  intersectionObserver.observe(sentinelRef.value)
}

watch(() => props.data.length, observeSentinel)

onMounted(() => {
  if (containerRef.value) {
    resizeObserver = new ResizeObserver(([entry]) => {
      containerWidth.value = entry?.contentRect.width ?? 0
    })
    resizeObserver.observe(containerRef.value)
  }
  observeSentinel()
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  intersectionObserver?.disconnect()
})
</script>

<style scoped>
.virtual-waterfall {
  width: 100%;
}

.waterfall-grid {
  width: 100%;
}

.waterfall-item {
  display: inline-block;
  width: 100%;
  margin-bottom: var(--card-gap);
  overflow: hidden;
  vertical-align: top;
  background: #fff;
  border: 1px solid #e1e6eb;
  border-radius: 12px;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  break-inside: avoid;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.waterfall-item:hover,
.waterfall-item:focus-visible {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.1);
}

.waterfall-item:focus-visible {
  outline: 2px solid #3175a3;
  outline-offset: 2px;
}

.image-wrap {
  overflow: hidden;
  background: linear-gradient(135deg, #f1f5f9, #e2e8f0);
}

.waterfall-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.waterfall-info {
  padding: 12px 14px 14px;
}

.waterfall-title {
  display: block;
  overflow: hidden;
  color: #172033;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.waterfall-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 9px;
}

.waterfall-category,
.waterfall-tag {
  padding: 1px 6px;
  color: #64748b;
  font-size: 12px;
  background: #f1f5f9;
  border-radius: 4px;
}

.waterfall-category {
  color: #365770;
  background: #eaf1f5;
}

@media (prefers-reduced-motion: reduce) {
  .waterfall-item {
    transition: none;
  }
  .waterfall-item:hover,
  .waterfall-item:focus-visible {
    transform: none;
  }
}

.state-panel {
  padding: 64px 24px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px dashed #dbe4f0;
  border-radius: 16px;
}

.scroll-sentinel {
  height: 1px;
}

@media (max-width: 575px) {
  .waterfall-item {
    margin-bottom: 10px;
    border-radius: 10px;
  }

  .waterfall-info {
    padding: 9px 10px 11px;
  }

  .waterfall-tags {
    gap: 4px;
    margin-top: 6px;
  }

  .waterfall-tag {
    display: none;
  }
}
</style>
