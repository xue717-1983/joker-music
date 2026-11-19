<script setup lang="ts">
import { onMounted, ref } from 'vue'
import DefaultLayout from '@/layout/index.vue'
import router from '@/routers'
import vinylImage from '@/assets/vinyl.png'

const booting = ref(true)
const progress = ref(8)

onMounted(async () => {
  const startedAt = Date.now()
  const progressTimer = window.setInterval(() => {
    if (progress.value < 92) {
      progress.value = Math.min(92, progress.value + Math.max(1, (92 - progress.value) * 0.08))
    }
  }, 120)

  await router.isReady()
  await new Promise(resolve => window.setTimeout(resolve, Math.max(0, 950 - (Date.now() - startedAt))))
  window.clearInterval(progressTimer)
  progress.value = 100
  window.setTimeout(() => {
    booting.value = false
  }, 260)
})
</script>

<template>
  <DefaultLayout v-show="!booting" />
  <Transition name="music-boot">
    <div v-if="booting" class="music-boot-screen" role="status" aria-live="polite" aria-label="Joker Music 正在加载">
      <div class="music-boot-content">
        <div class="music-boot-mark" aria-hidden="true">
          <img src="/joker-logo.svg" alt="" />
          <div class="music-boot-record">
            <img :src="vinylImage" alt="" />
            <span />
          </div>
        </div>
        <div class="music-boot-brand">Joker Music</div>
        <div class="music-boot-meter" aria-hidden="true">
          <span :style="{ width: `${progress}%` }" />
        </div>
        <p class="music-boot-caption">正在加载</p>
      </div>
      <div class="music-boot-version" aria-hidden="true">MUSIC FOR EVERY MOMENT</div>
    </div>
  </Transition>
</template>

<style scoped>
.music-boot-screen {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: grid;
  place-items: center;
  overflow: hidden;
  color: #f5f5f5;
  background: #111;
}

.music-boot-screen::before {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at 50% 42%, rgb(230 0 38 / 14%), transparent 46%);
  content: '';
  pointer-events: none;
}

.music-boot-content {
  position: relative;
  display: flex;
  width: min(320px, calc(100vw - 48px));
  flex-direction: column;
  align-items: center;
}

.music-boot-mark {
  position: relative;
  display: grid;
  width: 104px;
  aspect-ratio: 1;
  place-items: center;
}

.music-boot-mark > img {
  position: relative;
  z-index: 2;
  width: 62px;
  height: 62px;
  border-radius: 50%;
}

.music-boot-record {
  position: absolute;
  inset: 5px;
  overflow: hidden;
  border: 1px solid rgb(255 255 255 / 12%);
  border-radius: 50%;
  animation: boot-spin 3.2s linear infinite;
}

.music-boot-record img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.76;
}

.music-boot-record span {
  position: absolute;
  inset: 43%;
  border: 2px solid #e60026;
  border-radius: 50%;
  background: #111;
  box-shadow: 0 0 16px rgb(230 0 38 / 42%);
}

.music-boot-brand {
  margin-top: 22px;
  font-size: 22px;
  font-weight: 600;
  color: #fff;
}

.music-boot-meter {
  width: 100%;
  height: 3px;
  margin-top: 38px;
  overflow: hidden;
  border-radius: 3px;
  background: #353535;
}

.music-boot-meter span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #e60026;
  box-shadow: 0 0 12px rgb(230 0 38 / 60%);
  transition: width 180ms ease-out;
}

.music-boot-caption {
  margin-top: 12px;
  color: #8b8b8b;
  font-size: 12px;
}

.music-boot-version {
  position: absolute;
  bottom: max(28px, env(safe-area-inset-bottom));
  color: #666;
  font-size: 10px;
}

.music-boot-enter-active,
.music-boot-leave-active {
  transition: opacity 260ms ease;
}

.music-boot-enter-from,
.music-boot-leave-to {
  opacity: 0;
}

@keyframes boot-spin {
  to {
    transform: rotate(360deg);
  }
}

@media (prefers-reduced-motion: reduce) {
  .music-boot-record {
    animation-duration: 12s;
  }

  .music-boot-enter-active,
  .music-boot-leave-active {
    transition-duration: 100ms;
  }
}
</style>
