<template>
  <header class="auth-header">
    <img :src="logoUrl" alt="郁离云图库" width="609" height="160" />
    <h2>{{ title }}</h2>
    <p>企业级智能协同云图库</p>
  </header>
</template>

<script setup lang="ts">
defineProps<{ title: string }>()

const logoUrl = `${import.meta.env.BASE_URL}branding/logo.png`
</script>

<style scoped>
.auth-header {
  padding-top: 24px;
  text-align: center;
}

.auth-header img {
  display: block;
  width: 240px;
  max-width: 100%;
  height: auto;
  margin: 0 auto 16px;
}

.auth-header h2,
.auth-header p {
  margin: 0 0 16px;
}

.auth-header p {
  color: #bbb;
}
</style>
