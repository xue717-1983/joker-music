<script setup lang="ts">
import { Icon } from '@iconify/vue'
import Avatar from './components/avatar.vue'
const route = useRoute()
const router = useRouter()
const currentIcon = ref('material-symbols:wb-sunny-outline-rounded')
const theme = themeStore()
import { useDark, useToggle } from '@vueuse/core'

const searchText = ref('')
const submitSearch = () => {
  const query = searchText.value.trim()
  if (!query) return
  router.push({ path: '/search', query: { query } })
}

const isDark = useDark({
  selector: 'html',
  attribute: 'class',
  valueDark: 'dark',
  valueLight: 'light',
  initialValue: 'dark',
})
const toggleDark = useToggle(isDark)

const toggleMode = () => {
  theme.setDark(!isDark.value)
  toggleDark()
}

// 初始化时根据 store 设置图标
watch(
  () => theme.isDark,
  (newValue) => {
    currentIcon.value = newValue
      ? 'mdi:weather-night'
      : 'material-symbols:wb-sunny-outline-rounded'
  },
  { immediate: true }
)

// 赋值到搜索框
watch(
  () => route.query,
  (newValue) => {
    if (newValue.query) {
      searchText.value = newValue.query as string
    }
  },
  { immediate: true }
)
</script>
<template>
  <header class="joker-header px-2 sm:px-4 py-2 flex items-center gap-2">
    <button class="flex relative w-auto sm:w-60 items-center shrink-0" @click="router.push('/')">
      <img src="/joker-logo.svg" alt="Joker Music" class="w-10 h-10 sm:ml-2" />
      <span class="brand-title hidden sm:flex ml-3 text-xl font-semibold tracking-normal">Joker Music</span>
    </button>
    <!-- 输入框和头像 -->
    <div class="flex items-center gap-2 sm:gap-3 min-w-0">
      <div class="relative mr-0 sm:mr-6">
        <Icon
          icon="mdi:magnify"
          class="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 text-xl"
        />
        <input
          v-model="searchText"
          type="text"
          class="mt-0.5 w-36 sm:w-64 text-sm pl-10 pr-3 py-2 rounded-full focus:outline-none focus:ring-2 focus:ring-primary transition-all duration-300 focus:w-44 sm:focus:w-80 search-bg"
          placeholder="搜索音乐、歌手、歌单"
          @keyup.enter="submitSearch"
        />
      </div>
      <button class="header-icon-button hidden sm:grid" title="切换主题" @click="toggleMode">
        <Icon class="text-xl" :icon="currentIcon" />
      </button>
    </div>
    <div class="ml-auto flex items-center gap-1 sm:gap-3"><Avatar /></div>
  </header>
</template>

