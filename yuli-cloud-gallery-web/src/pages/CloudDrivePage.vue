<script setup lang="ts">
import { CloudOutlined, ExportOutlined } from '@ant-design/icons-vue'
import { CLOUD_DRIVE_URL } from '@/constants/links'
</script>

<template>
  <section class="cloud-drive" aria-labelledby="drive-title">
    <CloudOutlined class="drive-icon" aria-hidden="true" />
    <h1 id="drive-title">云梦空间</h1>
    <p>{{ CLOUD_DRIVE_URL ? '在新标签页打开云梦空间，或返回公共图库继续浏览。' : '当前站点尚未配置云梦空间地址。' }}</p>
    <a-space wrap>
      <a-button v-if="CLOUD_DRIVE_URL" type="primary" :href="CLOUD_DRIVE_URL" target="_blank" rel="noopener">
        打开云梦空间 <ExportOutlined aria-hidden="true" />
      </a-button>
      <RouterLink to="/">返回公共图库</RouterLink>
    </a-space>
  </section>
</template>

<style scoped>
.cloud-drive {
  max-width: 620px;
  margin: clamp(16px, 6vw, 80px) auto;
  padding: clamp(24px, 5vw, 52px);
  background: #fff;
  border: 1px solid #dde5eb;
  border-radius: 16px;
}
.drive-icon { color: #21677d; font-size: 36px; }
h1 { margin: 12px 0 8px; color: #183b49; }
p { margin-bottom: 24px; color: #526876; }
</style>
