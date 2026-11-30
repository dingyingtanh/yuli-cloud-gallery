<template>
  <div id="searchPicturePage">
    <header class="page-heading">
      <div>
        <span class="eyebrow">VISUAL SEARCH</span>
        <h1>以图搜图</h1>
        <p>基于当前图片查找视觉风格相近的内容</p>
      </div>
      <a-card class="source-card" :bordered="false">
        <GalleryImage :picture="picture" sizes="auto, (max-width: 575px) 100vw, 200px" />
        <strong>{{ picture.name ?? '搜索原图' }}</strong>
      </a-card>
    </header>

    <section class="result-section">
      <div class="section-title">
        <h2>识图结果</h2>
        <span v-if="!loading">{{ dataList.length }} 张相似图片</span>
      </div>
      <div v-if="loading" class="state-panel">
        <a-skeleton active :paragraph="{ rows: 8 }" />
      </div>
      <div v-else-if="dataList.length > 0" class="result-waterfall">
        <a
          v-for="(result, index) in dataList"
          :key="`${result.fromUrl ?? 'result'}-${index}`"
          class="result-card"
          :href="result.fromUrl"
          target="_blank"
          rel="noopener noreferrer"
        >
          <img :src="result.thumbUrl" :alt="`相似图片 ${index + 1}`" loading="lazy" decoding="async" />
          <span>查看来源</span>
        </a>
      </div>
      <a-empty v-else-if="error" class="state-panel" :description="error">
        <a-button v-if="retryable" @click="search">重新加载</a-button>
      </a-empty>
      <a-empty v-else class="state-panel" description="暂未找到相似图片" />
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { PIC_REVIEW_STATUS_ENUM } from '@/constants/picture'
import { useRoute } from 'vue-router'
import GalleryImage from '@/components/GalleryImage.vue'
import { getPictureVoById, searchPictureByPicture } from '@/services/api/pictureController.ts'

const route = useRoute()
const pictureId = computed<string | undefined>(() => {
  const raw = route.query.pictureId
  return typeof raw === 'string' ? raw : undefined
})
const picture = ref<API.PictureVO>({})
const dataList = ref<API.ImageSearchResult[]>([])
const loading = ref(true)

const error = ref('')
const retryable = ref(false)
let version = 0
async function search() {
  const current = ++version
  const id = pictureId.value
  error.value = ''
  retryable.value = false
  loading.value = true
  picture.value = {}
  dataList.value = []
  try {
    if (!id) throw new Error('图片编号无效')
    const detail = await getPictureVoById({ id })
    if (current !== version) return
    if (detail.data.code !== 0 || !detail.data.data) throw new Error(detail.data.message || '图片不可用')
    picture.value = detail.data.data
    if (picture.value.spaceId || picture.value.reviewStatus !== PIC_REVIEW_STATUS_ENUM.PASS) {
      error.value = '仅支持搜索审核通过的公共图片'
      return
    }
    const { data } = await searchPictureByPicture({ pictureId: id })
    if (current !== version) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '搜索失败')
    dataList.value = data.data
  } catch (cause) {
    if (current === version) {
      error.value = cause instanceof Error ? cause.message : '搜索失败'
      retryable.value = !!id
    }
  } finally {
    if (current === version) loading.value = false
  }
}
watch(pictureId, search, { immediate: true })
</script>

<style scoped>
#searchPicturePage {
  max-width: 1480px;
  margin: 0 auto 24px;
}

.page-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  margin-bottom: 24px;
  padding: 28px 32px;
  background: linear-gradient(135deg, #f8fbff, #f6f3ff);
  border: 1px solid #e8eef8;
  border-radius: 20px;
}

.eyebrow {
  color: #1677ff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
}

.page-heading h1 {
  margin: 6px 0;
  color: #172033;
  font-size: 32px;
}

.page-heading p {
  margin: 0;
  color: #64748b;
}

.source-card {
  width: 220px;
  overflow: hidden;
  border-radius: 14px;
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.1);
}

.source-card :deep(.ant-card-body) {
  padding: 10px;
}

.source-card img {
  display: block;
  width: 100%;
  height: 120px;
  margin-bottom: 8px;
  object-fit: cover;
  border-radius: 9px;
}

.source-card strong {
  display: block;
  overflow: hidden;
  color: #334155;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.result-section {
  min-height: 360px;
}

.section-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title h2 {
  margin: 0;
}

.section-title span {
  color: #94a3b8;
  font-size: 13px;
}

.result-waterfall {
  column-count: 5;
  column-gap: 18px;
}

.result-card {
  position: relative;
  display: inline-block;
  width: 100%;
  margin-bottom: 18px;
  overflow: hidden;
  background: #eef2f7;
  border-radius: 14px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08);
  break-inside: avoid;
}

.result-card img {
  display: block;
  width: 100%;
  min-height: 150px;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.result-card span {
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 4px 9px;
  color: #fff;
  font-size: 12px;
  background: rgba(15, 23, 42, 0.72);
  border-radius: 999px;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.result-card:hover img {
  transform: scale(1.03);
}

.result-card:hover span,
.result-card:focus-visible span {
  opacity: 1;
}

.state-panel {
  padding: 64px 24px;
  background: #fff;
  border: 1px dashed #dbe4f0;
  border-radius: 16px;
}

@media (max-width: 1199px) {
  .result-waterfall {
    column-count: 4;
  }
}

@media (max-width: 899px) {
  .result-waterfall {
    column-count: 3;
  }
}

@media (max-width: 575px) {
  .page-heading {
    align-items: stretch;
    flex-direction: column;
    padding: 22px 18px;
  }

  .source-card {
    width: 100%;
  }

  .result-waterfall {
    column-count: 2;
    column-gap: 10px;
  }

  .result-card {
    margin-bottom: 10px;
    border-radius: 10px;
  }
}
</style>
