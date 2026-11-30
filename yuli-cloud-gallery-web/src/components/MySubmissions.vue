<template>
  <a-card id="submissions" title="我的投稿" :bordered="false">
    <template #extra>
      <a-select v-model:value="status" aria-label="按审核状态筛选" style="width: 112px">
        <a-select-option value="all">全部状态</a-select-option>
        <a-select-option v-for="(label, value) in PIC_REVIEW_STATUS_MAP" :key="value" :value="Number(value)">
          {{ label }}
        </a-select-option>
      </a-select>
    </template>
    <a-spin :spinning="loading">
      <div v-if="error" role="alert">
        {{ error }}
        <a-button type="link" @click="load">重新加载</a-button>
      </div>
      <a-list v-else :data-source="records" :locale="{ emptyText: '暂无符合条件的公共投稿' }">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta>
              <template #title>
                <RouterLink :to="{ name: '图片详情', params: { id: item.id } }">
                  {{ item.name || '未命名图片' }}
                </RouterLink>
                <a-tag>{{ PIC_REVIEW_STATUS_MAP[item.reviewStatus] }}</a-tag>
              </template>
              <template v-if="item.reviewStatus === PIC_REVIEW_STATUS_ENUM.REJECT" #description>
                退回原因：{{ item.reviewMessage || '未记录原因' }}
              </template>
            </a-list-item-meta>
            <RouterLink v-if="item.reviewStatus === PIC_REVIEW_STATUS_ENUM.REJECT"
              :to="{ path: '/add_picture', query: { id: item.id, from: 'submissions' } }">
              修改并重提
            </RouterLink>
          </a-list-item>
        </template>
      </a-list>
    </a-spin>
    <a-pagination v-if="total > pageSize" v-model:current="page" :page-size="pageSize"
      :total="total" :show-size-changer="false" />
  </a-card>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { getMySubmissions, type Submission } from '@/services/api/submission'
import { PIC_REVIEW_STATUS_ENUM, PIC_REVIEW_STATUS_MAP } from '@/constants/picture'

const records = ref<Submission[]>([])
const status = ref<number | 'all'>('all')
const page = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)
const error = ref('')
let version = 0

async function load() {
  const request = ++version
  error.value = ''
  loading.value = true
  try {
    const { data } = await getMySubmissions(page.value, pageSize, status.value === 'all' ? undefined : status.value)
    if (request !== version) return
    if (data.code !== 0 || !data.data) throw new Error(data.message || '投稿加载失败')
    records.value = data.data.records
    total.value = Number(data.data.total)
    if (!records.value.length && page.value > 1) page.value = Math.max(1, Math.ceil(total.value / pageSize))
  } catch (cause) {
    if (request === version) error.value = cause instanceof Error ? cause.message : '投稿加载失败'
  } finally {
    if (request === version) loading.value = false
  }
}

watch(status, () => { page.value = 1 })
watch([status, page], load, { immediate: true })
</script>

<style scoped>
#submissions { margin-top: 20px; }
.ant-tag { margin-inline-start: 8px; }
</style>
