<template>
  <section>
    <label>
      选择多张本地图片
      <input type="file" multiple :accept="rules.accept" @change="chooseFiles" />
    </label>
    <p>{{ rules.formatHint }} · 单张最大 {{ rules.maxSizeMb }} MB</p>
    <ul aria-live="polite">
      <li v-for="item in items" :key="item.key">
        <span>{{ item.file.name }}</span>
        <span>{{ labels[item.state] }}</span>
        <span v-if="item.detail">{{ item.detail }}</span>
        <a-button v-if="item.state === 'failed' && item.retryable" size="small" @click="retry(item)">重试此项</a-button>
        <RouterLink v-if="item.pictureId" :to="{ name: '图片详情', params: { id: item.pictureId } }">查看图片</RouterLink>
      </li>
    </ul>
    <RouterLink v-if="hasUncertain" :to="'/space/' + spaceId" target="_blank" rel="noopener">
      打开空间核对待确认的图片
    </RouterLink>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { uploadPicture } from '@/services/api/pictureController'
import { pictureUploadRules } from '@/utils/pictureUploadRules'

const props = defineProps<{ spaceId: string }>()
type State = 'pending' | 'uploading' | 'success' | 'failed' | 'uncertain'
interface QueueItem {
  key: number
  file: File
  state: State
  retryable: boolean
  detail: string
  pictureId?: string
}

const labels: Record<State, string> = {
  pending: '等待上传', uploading: '正在上传', success: '已保存', failed: '失败', uncertain: '结果待确认',
}
const rules = pictureUploadRules(true)
const items = ref<QueueItem[]>([])
const hasUncertain = computed(() => items.value.some(item => item.state === 'uncertain'))
let nextKey = 0
let running = false
let mounted = true
onBeforeUnmount(() => { mounted = false })

function chooseFiles(event: Event) {
  const input = event.target as HTMLInputElement
  for (const file of Array.from(input.files ?? [])) {
    const detail = rules.validate(file)
    items.value.push({ key: ++nextKey, file, detail, state: detail ? 'failed' : 'pending', retryable: false })
  }
  input.value = ''
  void processQueue()
}

function retry(item: QueueItem) {
  if (item.state !== 'failed' || !item.retryable) return
  item.state = 'pending'
  item.detail = ''
  item.retryable = false
  void processQueue()
}

async function processQueue() {
  if (running) return
  running = true
  try {
    // 逐张提交，保留每一项的结果。网络错误后可能已入库，不自动重传。
    while (mounted) {
      const item = items.value.find(entry => entry.state === 'pending')
      if (!item) break
      item.state = 'uploading'
      try {
        const { data } = await uploadPicture({ spaceId: props.spaceId }, item.file)
        if (data.code === 0 && data.data?.id) {
          item.state = 'success'
          item.pictureId = String(data.data.id)
        } else if (data.code != null && [40000, 40100, 40101, 40300, 40400, 50001].includes(data.code)) {
          item.state = 'failed'
          item.retryable = true
          item.detail = data.message || '服务器未接受此文件'
        } else {
          item.state = 'uncertain'
          item.detail = '请在空间中核对保存结果'
        }
      } catch {
        item.state = 'uncertain'
        item.detail = '连接中断，请在空间中核对保存结果'
      }
    }
  } finally {
    running = false
  }
}
</script>

<style scoped>
label { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
ul { list-style: none; padding: 0; }
li { display: flex; flex-wrap: wrap; align-items: baseline; gap: 10px; padding: 8px 0; border-bottom: 1px solid #dae4e7; }
</style>
