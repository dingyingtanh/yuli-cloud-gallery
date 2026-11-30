<script setup lang="ts"></script>

<template>
  <router-view />
</template>

<style>
:root {
  color: #172033;
  font-family: Inter, "PingFang SC", "Microsoft YaHei", sans-serif;
  background: #f6f8fb;
  font-synthesis: none;
  text-rendering: optimizeLegibility;
}

* {
  box-sizing: border-box;
}

html {
  min-width: 320px;
  background: #f6f8fb;
}

body {
  min-width: 320px;
  min-height: 100vh;
  margin: 0;
  background: #f6f8fb;
}

img {
  max-width: 100%;
}

button,
a {
  -webkit-tap-highlight-color: transparent;
}
</style>
