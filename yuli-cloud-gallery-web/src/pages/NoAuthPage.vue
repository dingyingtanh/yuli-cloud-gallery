<template>
  <div class="no-auth-container">
    <div class="error-content">
      <div class="error-icon">
        <a-icon :component="LockOutlined" :size="80" />
      </div>
      <h1 class="error-code">403</h1>
      <h2 class="error-title">抱歉，您没有访问权限</h2>
      <p class="error-desc">您当前的账号没有权限访问该页面，请联系管理员获取权限</p>
      <div class="error-actions">
        <a-button type="primary" @click="goBack">
          <a-icon :component="ArrowLeftOutlined" />
          返回上一页
        </a-button>
        <a-button @click="goHome">
          <a-icon :component="HomeOutlined" />
          返回首页
        </a-button>
      </div>
    </div>
    <div class="error-decoration">
      <div class="decoration-circle circle-1"></div>
      <div class="decoration-circle circle-2"></div>
      <div class="decoration-circle circle-3"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { LockOutlined, ArrowLeftOutlined, HomeOutlined } from '@ant-design/icons-vue'

const router = useRouter()

const goBack = () => {
  router.back()
}

const goHome = () => {
  router.push('/')
}
</script>

<style scoped>
.no-auth-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(to right, #fefefe, #fff);
  position: relative;
  overflow: hidden;
}

.error-content {
  text-align: center;
  z-index: 1;
  animation: fadeInUp 0.6s ease-out;
}

.error-icon {
  width: 120px;
  height: 120px;
  margin: 0 auto 24px;
  background: #f0f0f0;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ff4d4f;
  backdrop-filter: blur(10px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.error-code {
  font-size: 72px;
  font-weight: 700;
  color: #fff;
  margin: 0 0 16px;
  text-shadow: 0 4px 20px rgba(0, 0, 0, 0.2);
}

.error-title {
  font-size: 24px;
  font-weight: 600;
  color: #fff;
  margin: 0 0 12px;
}

.error-desc {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 32px;
  max-width: 400px;
}

.error-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.error-actions :deep(.ant-btn) {
  padding: 10px 24px;
  font-size: 14px;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.error-actions :deep(.ant-btn-primary) {
  background: #1890ff;
  color: #fff;
  border: none;
}

.error-actions :deep(.ant-btn-primary:hover) {
  background: #40a9ff;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3);
}

.error-actions :deep(.ant-btn-default) {
  background: #fff;
  color: #333;
  border: 1px solid #d9d9d9;
}

.error-actions :deep(.ant-btn-default:hover) {
  background: #f5f5f5;
  transform: translateY(-2px);
  border-color: #40a9ff;
  color: #40a9ff;
}

.error-decoration {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
}

.decoration-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  animation: float 6s ease-in-out infinite;
}

.circle-1 {
  width: 300px;
  height: 300px;
  top: -150px;
  right: -150px;
  animation-delay: 0s;
}

.circle-2 {
  width: 200px;
  height: 200px;
  bottom: -100px;
  left: -100px;
  animation-delay: -2s;
}

.circle-3 {
  width: 150px;
  height: 150px;
  top: 50%;
  left: -75px;
  animation-delay: -4s;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes float {
  0%,
  100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-20px) rotate(180deg);
  }
}
</style>
