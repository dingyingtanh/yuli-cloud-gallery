<template>
  <img
    v-if="source"
    :src="fallback || source"
    :srcset="fallback ? undefined : srcset"
    :sizes="sizes"
    :width="picture.picWidth"
    :height="picture.picHeight"
    :alt="picture.name || '图库图片'"
    loading="lazy"
    decoding="async"
    @error="tryAlternate"
  />
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

type GalleryPicture = Pick<
  API.PictureVO,
  'name' | 'url' | 'thumbnailUrl' | 'picWidth' | 'picHeight'
>

const props = withDefaults(defineProps<{ picture: GalleryPicture; sizes?: string }>(), {
  sizes: 'auto, (max-width: 575px) 50vw, (max-width: 899px) 33vw, (max-width: 1279px) 25vw, 20vw',
})

// COS scales both dimensions to fit a square. A portrait thumbnail is narrower than the limit.
const thumbnailWidth = computed(() => {
  const { thumbnailUrl, picWidth, picHeight } = props.picture
  if (!thumbnailUrl || !picWidth || !picHeight) return 0
  const path = thumbnailUrl.split(/[?#]/, 1)[0] ?? ''
  let limit: number
  if (path.endsWith('_thumb_768.webp')) limit = 768
  else if (/_thumbnail\.[^/]+$/i.test(path)) limit = 256
  else return 0
  return Math.max(1, Math.round(picWidth * Math.min(1, limit / Math.max(picWidth, picHeight))))
})

const source = computed(() => {
  const { thumbnailUrl, url } = props.picture
  return thumbnailWidth.value ? thumbnailUrl : url || thumbnailUrl
})
const srcset = computed(() => {
  const { thumbnailUrl, url, picWidth } = props.picture
  const width = thumbnailWidth.value
  if (!width || !picWidth || width >= picWidth || !url || url === thumbnailUrl) return undefined
  return `${thumbnailUrl} ${width}w, ${url} ${picWidth}w`
})

const fallback = ref('')
watch(
  () => [props.picture.url, props.picture.thumbnailUrl],
  () => {
    fallback.value = ''
  },
)

const tryAlternate = (event: Event) => {
  const { url, thumbnailUrl } = props.picture
  if (fallback.value || !url || !thumbnailUrl || url === thumbnailUrl) return
  const image = event.currentTarget as HTMLImageElement
  fallback.value = image.currentSrc === new URL(url, document.baseURI).href ? thumbnailUrl : url
}
</script>
