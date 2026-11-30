<template>
  <div class="publication" role="status">
    <div class="publication-heading">
      <strong>{{ locationLabel }}</strong>
      <span v-if="!spaceId && reviewLabel" class="review">{{ reviewLabel }}</span>
    </div>
    <p v-if="spaceId">
      {{ picture ? '图片已保存到此空间。' : '图片将保存到此空间。' }}
      <RouterLink :to="`/space/${spaceId}`">打开所属空间</RouterLink>
    </p>
    <p v-else-if="!picture || picture.reviewStatus === PIC_REVIEW_STATUS_ENUM.REVIEWING">
      审核通过后会出现在公共图库。
    </p>
    <p v-else-if="picture.reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS">
      <RouterLink to="/"> 在公共图库查看 </RouterLink>
    </p>
    <p v-else-if="picture.reviewStatus === PIC_REVIEW_STATUS_ENUM.REJECT">
      此图片未在公共图库展示。
    </p>
    <p v-else>审核状态暂不可用。公共图库展示已通过审核的图片。</p>
    <RouterLink v-if="!spaceId && ownSubmission" to="/user/profile#submissions">查看我的投稿</RouterLink>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLonginUserStore } from '@/stores/useLonginUserStore'
import { PIC_REVIEW_STATUS_ENUM, PIC_REVIEW_STATUS_MAP } from '@/constants/picture'

const props = defineProps<{
  picture?: API.PictureVO
  spaceId?: string | number
  spaceName?: string
}>()
const userStore = useLonginUserStore()
const ownSubmission = computed(() => userStore.loginUser.id && props.picture?.userId
  && String(userStore.loginUser.id) === String(props.picture.userId))
const locationLabel = computed(() => {
  if (!props.spaceId) return '公共图库'
  return props.spaceName || `空间 ${props.spaceId}`
})
const reviewLabel = computed(() => {
  const status = props.picture?.reviewStatus
  if (status == null) return ''
  return PIC_REVIEW_STATUS_MAP[status] ? `审核状态 · ${PIC_REVIEW_STATUS_MAP[status]}` : ''
})
</script>

<style scoped>
.publication {
  padding: 12px 14px;
  border-inline-start: 3px solid #7fa3ae;
  border-radius: 4px;
  background: #f1f6f7;
  color: #25454f;
  font-size: 13px;
}
.publication-heading {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 4px 12px;
}
.review {
  color: #526876;
}
p {
  margin: 4px 0 0;
  color: #506875;
}
a {
  color: #215c83;
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
