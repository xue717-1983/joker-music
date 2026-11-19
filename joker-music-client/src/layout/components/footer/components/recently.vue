<script setup lang="ts">
import { formatMillisecondsToTime } from '@/utils'
import { trackModel } from '@/stores/interface'
const audio = AudioStore()
const { loadTrack, play, pause, isPlaying, audioElement } = useAudioPlayer()

const mouseOverIndex = ref(-1) // 用于跟踪鼠标悬停的索引

const playMusic = async (song: trackModel) => {
  audio.addTracks(song)
  // 加载
  if (await loadTrack()) play()
}

const handleClearAll = () => {
  audio.clearTracks()
  if (audioElement.value) {
    audioElement.value.pause()
    audioElement.value.src = ''
    audioElement.value.load()
  }
}

const handleRemoveTrack = async (song: trackModel) => {
  const removedIndex = audio.trackList.findIndex(track => track.id === song.id)
  const wasCurrentTrack = removedIndex === audio.currentSongIndex
  const shouldResume = isPlaying.value

  audio.deleteTrack(song.id)
  if (!wasCurrentTrack) return

  if (audio.trackList.length === 0) {
    pause()
    audioElement.value?.removeAttribute('src')
    audioElement.value?.load()
    return
  }

  if (await loadTrack() && shouldResume) play()
}
</script>
<template>
  <el-popover :width="450" trigger="click" placement="top-end" popper-class="!rounded-lg !p-0">
    <template #reference>
      <div class="flex items-center">
        <button class="p-2 rounded-full hover:bg-hoverMenuBg transition w-9">
          <icon-ri-play-list-2-fill class="w-full h-full" />
        </button>
      </div>
    </template>
    <div class="bg-popoverBg rounded-lg p-2">
      <div class="flex items-center justify-between mb-2">
        <span class="text-sm text-gray-400">播放列表</span>
        <button class="p-2 rounded-full hover:bg-hoverMenuBg transition" @click="handleClearAll">
          <icon-material-symbols:delete-outline-rounded class="text-sm text-gray-500" />
        </button>
      </div>
      <div class="flex flex-col">
        <el-scrollbar class="h-96">
          <div v-for="(item, index) in audio.trackList" :key="index" @click="playMusic(item)"
            @mouseover="mouseOverIndex = index" @mouseleave="mouseOverIndex = -1"
            class="flex items-center gap-2 p-2 my-1 rounded-lg transition group cursor-pointer"
            :class="`hover:bg-gray-300 ${audio.currentSongIndex == index ? 'bg-gray-300 dark:bg-[#414243]' : ''} dark:hover:bg-[#414243] `">
            <div class="w-10 h-auto rounded-lg overflow-hidden relative">
              <img :src="item.cover" alt="" />
              <!-- Play 按钮，使用 group-hover 控制透明度 -->
              <div
                class="absolute inset-0 flex items-center justify-center text-white opacity-0 transition-opacity duration-300 z-10 group-hover:opacity-100 group-hover:bg-black/50 rounded-md">
                <icon-tabler:player-play-filled class="text-lg" />
              </div>
            </div>
            <div class="flex-1">
              <div class="text-sm">{{ item.title }}</div>
              <div class="text-xs text-gray-400">{{ item.artist }}</div>
            </div>
            <div class="text-xs text-gray-400">
              {{ formatMillisecondsToTime(Number(item.duration) * 1000) }}
            </div>
            <div class="flex items-center">
              <el-tooltip content="上移" placement="top">
                <el-button v-show="mouseOverIndex === index" type="primary" text circle aria-label="上移歌曲"
                  :disabled="index === 0" @click.stop="audio.moveTrack(index, index - 1)">
                  <icon-mdi:arrow-up class="text-lg" />
                </el-button>
              </el-tooltip>
              <el-tooltip content="下移" placement="top">
                <el-button v-show="mouseOverIndex === index" type="primary" text circle aria-label="下移歌曲"
                  :disabled="index === audio.trackList.length - 1"
                  @click.stop="audio.moveTrack(index, index + 1)">
                  <icon-mdi:arrow-down class="text-lg" />
                </el-button>
              </el-tooltip>
            </div>
            <el-button v-show="mouseOverIndex == index" type="primary" text circle aria-label="从播放队列移除"
              @click.stop="handleRemoveTrack(item)">
              <icon-material-symbols:delete-outline-rounded class="text-lg text-gray-500" />
            </el-button>
          </div>
        </el-scrollbar>
      </div>
    </div>
  </el-popover>
</template>
