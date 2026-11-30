<template>
  <div id="basicLayout">
    <a-layout class="app-shell">
      <a-layout-header class="header">
        <GlobalHeader />
      </a-layout-header>
      <a-layout>
        <GlobaSider class="sider" />
        <a-layout-content class="content">
          <router-view />
        </a-layout-content>
      </a-layout>
      <a-layout-footer v-if="CLOUD_DRIVE_URL" class="footer">
        <a :href="CLOUD_DRIVE_URL" target="_blank" rel="noopener">
          云梦空间
        </a>
      </a-layout-footer>
    </a-layout>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { CLOUD_DRIVE_URL } from '@/constants/links'
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobaSider from '@/components/GlobaSider.vue'
import { useLonginUserStore } from '@/stores/useLonginUserStore.ts'

const loginUserStore = useLonginUserStore()

onMounted(() => {
  loginUserStore.fetchLoginUser()
})
</script>


<style scoped>
.app-shell {
  min-height: 100vh;
  background: #f6f8fb;
}

#basicLayout .header {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 64px;
  padding-inline: 24px;
  color: unset;
  background: rgba(255, 255, 255, 0.94);
  border-bottom: 1px solid #edf1f7;
  backdrop-filter: blur(14px);
}

#basicLayout .content {
  min-width: 0;
  margin-bottom: 48px;
  padding: 28px clamp(16px, 3vw, 42px);
  background: #f6f8fb;
}

#basicLayout .sider {
  background: #fff;
  border-right: 1px solid #edf1f7;
}

#basicLayout :deep(.ant-menu-root) {
  border: none !important;
}

#basicLayout .footer {
  padding: 16px;
  color: #94a3b8;
  text-align: center;
  background: #f6f8fb;
}

#basicLayout .footer a {
  color: #64748b;
}

@media (max-width: 767px) {
  #basicLayout .header {
    height: 58px;
    padding-inline: 12px;
  }

  #basicLayout .content {
    margin-bottom: 24px;
    padding: 16px 10px;
  }

  #basicLayout .footer {
    padding: 12px;
    font-size: 12px;
  }
}
</style>

