<script setup lang="ts">
import { getAllArtists, getAllPlaylists, getAllSongs } from '@/api/system'
import type { Song } from '@/api/interface'
import coverImg from '@/assets/cover.png'
import { ElMessage } from 'element-plus'

type SearchTab = 'songs' | 'artists' | 'playlists'
type ArtistResult = {
  artistId: number
  artistName: string
  avatar: string | null
}
type PlaylistResult = {
  playlistId: number
  title: string
  coverUrl: string | null
}

const route = useRoute()
const router = useRouter()
const query = computed(() => String(route.query.query || '').trim())
const activeTab = ref<SearchTab>('songs')
const currentPage = ref(1)
const pageSize = ref(12)
const loading = ref(false)
const songs = ref<Song[]>([])
const artists = ref<ArtistResult[]>([])
const playlists = ref<PlaylistResult[]>([])
const totals = reactive({ songs: 0, artists: 0, playlists: 0 })
let requestId = 0

const tabs: { label: string; value: SearchTab }[] = [
  { label: '歌曲', value: 'songs' },
  { label: '歌手', value: 'artists' },
  { label: '歌单', value: 'playlists' },
]

const fetchResults = async () => {
  const keyword = query.value
  const currentRequestId = ++requestId
  if (!keyword) {
    loading.value = false
    songs.value = []
    artists.value = []
    playlists.value = []
    totals.songs = 0
    totals.artists = 0
    totals.playlists = 0
    return
  }

  loading.value = true
  const page = currentPage.value
  const size = pageSize.value
  const [songResult, artistResult, playlistResult] = await Promise.allSettled([
    getAllSongs({ pageNum: page, pageSize: size, songName: keyword, artistName: '', album: '' }),
    getAllArtists({ pageNum: page, pageSize: size, artistName: keyword, gender: null, area: null }),
    getAllPlaylists({ pageNum: page, pageSize: size, title: keyword, style: null }),
  ])

  if (currentRequestId !== requestId) return

  let failed = false
  if (songResult.status === 'fulfilled' && songResult.value.code === 0) {
    songs.value = (songResult.value.data?.items || []) as Song[]
    totals.songs = songResult.value.data?.total || 0
  } else {
    failed = true
  }
  if (artistResult.status === 'fulfilled' && artistResult.value.code === 0) {
    artists.value = (artistResult.value.data?.items || []) as ArtistResult[]
    totals.artists = artistResult.value.data?.total || 0
  } else {
    failed = true
  }
  if (playlistResult.status === 'fulfilled' && playlistResult.value.code === 0) {
    playlists.value = (playlistResult.value.data?.items || []) as PlaylistResult[]
    totals.playlists = playlistResult.value.data?.total || 0
  } else {
    failed = true
  }

  loading.value = false
  if (failed) ElMessage.error('部分搜索结果获取失败，请稍后重试')
}

const selectTab = (tab: SearchTab) => {
  activeTab.value = tab
  currentPage.value = 1
  void fetchResults()
}

watch(query, () => {
  currentPage.value = 1
  void fetchResults()
}, { immediate: true })

watch([currentPage, pageSize], () => void fetchResults())
</script>

<template>
  <div class="flex h-full min-h-0 flex-col overflow-hidden bg-background px-4 py-5 sm:px-6">
    <header class="mb-5 flex flex-wrap items-end justify-between gap-3 border-b pb-4">
      <div class="min-w-0">
        <p class="text-sm text-muted-foreground">搜索结果</p>
        <h1 class="mt-1 truncate text-xl font-semibold text-foreground">{{ query }}</h1>
      </div>
      <button class="text-sm text-primary hover:underline" @click="router.push('/library')">前往曲库</button>
    </header>

    <nav class="mb-4 flex shrink-0 gap-2 border-b" aria-label="搜索类型">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="border-b-2 px-4 py-2 text-sm transition-colors"
        :class="activeTab === tab.value ? 'border-primary font-semibold text-primary' : 'border-transparent text-muted-foreground hover:text-foreground'"
        @click="selectTab(tab.value)"
      >
        {{ tab.label }}
        <span class="ml-1 text-xs">{{ totals[tab.value] }}</span>
      </button>
    </nav>

    <div v-if="loading" class="flex min-h-0 flex-1 items-center justify-center text-sm text-muted-foreground">
      正在搜索…
    </div>
    <div v-else-if="activeTab === 'songs'" class="flex min-h-0 flex-1 flex-col">
      <Table v-if="songs.length" :data="songs" class="min-h-0 flex-1 overflow-x-hidden" />
      <el-empty v-else description="没有找到匹配的歌曲" />
    </div>
    <div v-else-if="activeTab === 'artists'" class="min-h-0 flex-1 overflow-y-auto">
      <div v-if="artists.length" class="grid grid-cols-[repeat(auto-fill,minmax(150px,1fr))] gap-5">
        <button
          v-for="artist in artists"
          :key="artist.artistId"
          class="group flex min-w-0 flex-col items-center gap-3 rounded-lg p-3 text-center transition-colors hover:bg-muted/60"
          @click="router.push(`/artist/${artist.artistId}`)"
        >
          <el-avatar :size="128" :src="artist.avatar || coverImg" :alt="artist.artistName" />
          <span class="max-w-full truncate text-sm font-medium">{{ artist.artistName }}</span>
        </button>
      </div>
      <el-empty v-else description="没有找到匹配的歌手" />
    </div>
    <div v-else class="min-h-0 flex-1 overflow-y-auto">
      <div v-if="playlists.length" class="grid grid-cols-[repeat(auto-fill,minmax(170px,1fr))] gap-5">
        <button
          v-for="playlist in playlists"
          :key="playlist.playlistId"
          class="min-w-0 overflow-hidden rounded-lg border text-left transition-colors hover:bg-muted/50"
          @click="router.push(`/playlist/${playlist.playlistId}`)"
        >
          <el-image :src="playlist.coverUrl || coverImg" :alt="playlist.title" fit="cover" class="aspect-square w-full" />
          <span class="block truncate p-3 text-sm font-medium">{{ playlist.title }}</span>
        </button>
      </div>
      <el-empty v-else description="没有找到匹配的歌单" />
    </div>

    <nav v-if="totals[activeTab] > pageSize" class="mt-3 flex shrink-0 justify-center">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="totals[activeTab]"
        :page-sizes="[12, 24, 36]"
        layout="total, sizes, prev, pager, next"
      />
    </nav>
  </div>
</template>
