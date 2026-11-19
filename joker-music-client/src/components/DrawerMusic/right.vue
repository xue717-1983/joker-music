<script setup lang="ts">
import type { SongDetail } from '@/api/interface'
import { ref, inject, type Ref, computed, watch, nextTick } from 'vue'
import { formatNumber } from '@/utils'
import coverImg from '@/assets/cover.png'
import { likeComment, cancelLikeComment, addSongComment, getSongDetail, getSongLyrics, deleteComment, getSongDownloadUrl } from '@/api/system'
import { getCurrentLyricIndex, parseLyrics, isSyncedLyrics } from '@/utils/lyrics'
import { ElMessage } from 'element-plus'
import { UserStore } from '@/stores/modules/user'
import { Icon } from '@iconify/vue'
import { useAudioPlayer } from '@/hooks/useAudioPlayer'

const songDetail = inject<Ref<SongDetail | null>>('songDetail')
const activeTab = ref<'lyrics' | 'comments'>('comments')
const lyricsLoading = ref(false)
const lyricsError = ref('')
const lyricsCanRetry = ref(false)
const lyricsSource = ref('')
const currentTime = inject<Ref<number>>('playerCurrentTime', ref(0))
const lyricsContainer = ref<HTMLElement | null>(null)
const userStore = UserStore()
const { seek, play, isPlaying } = useAudioPlayer()

// 获取当前用户名
const currentUsername = computed(() => userStore.userInfo?.username || '')
const downloading = ref(false)

const handleDownload = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('登录后即可下载歌曲')
    return
  }

  const song = songDetail.value
  if (!song?.songId) return

  downloading.value = true
  try {
    const response = await getSongDownloadUrl(song.songId)
    if (response.code !== 0 || typeof response.data !== 'string') {
      ElMessage.error(response.message || '获取下载地址失败')
      return
    }

    const link = document.createElement('a')
    link.href = response.data
    link.download = `${song.songName} - ${song.artistName}.mp3`
    link.rel = 'noopener'
    document.body.appendChild(link)
    link.click()
    link.remove()
  } catch (error: any) {
    ElMessage.error(error.message || '歌曲下载失败，请稍后重试')
  } finally {
    downloading.value = false
  }
}

// 评论相关
const commentContent = ref('')
const maxLength = 180
const lyricLines = computed(() => parseLyrics(songDetail.value?.lyric || ''))
const hasSyncedLyrics = computed(() => isSyncedLyrics(songDetail.value?.lyric || ''))
const timedLyricLines = computed(() => lyricLines.value.filter(line => line.time !== null))
const plainLyricLines = computed(() => lyricLines.value.filter(line => line.time === null))
const activeLyricIndex = computed(() => {
  if (!timedLyricLines.value.length || !hasSyncedLyrics.value) return -1
  return getCurrentLyricIndex(timedLyricLines.value, currentTime.value + 0.12)
})

const playLyricLine = (lineIndex: number) => {
  const line = timedLyricLines.value[lineIndex]
  if (!line || line.time === null) return

  seek(line.time)
  if (!isPlaying.value) play()
}

let lyricsRequestId = 0
const fetchLyrics = async (songId: number) => {
  const requestId = ++lyricsRequestId
  lyricsLoading.value = true
  lyricsError.value = ''
  lyricsCanRetry.value = false
  try {
    const response = await getSongLyrics(songId)
    if (requestId !== lyricsRequestId || songDetail.value?.songId !== songId) return
    if (response.code === 0 && typeof response.data === 'string' && response.data.trim()) {
      songDetail.value = { ...songDetail.value!, lyric: response.data }
      lyricsSource.value = response.message || 'LRCLIB'
    } else {
      const message = response.message || '暂未找到这首歌曲的歌词'
      lyricsError.value = message
      lyricsCanRetry.value = !/暂无可用歌词|纯音乐暂无歌词|未找到歌曲/.test(message)
    }
  } catch {
    if (requestId === lyricsRequestId) {
      lyricsError.value = '歌词服务暂不可用，请稍后重试'
      lyricsCanRetry.value = true
    }
  } finally {
    if (requestId === lyricsRequestId) lyricsLoading.value = false
  }
}

watch(
  [() => songDetail.value?.songId, activeTab],
  ([songId, tab]) => {
    lyricsRequestId++
    lyricsError.value = ''
    lyricsCanRetry.value = false
    lyricsLoading.value = false
    if (!songId || tab !== 'lyrics') return
    if (songDetail.value?.lyric?.trim()) {
      lyricsSource.value = '本地曲库'
      return
    }
    lyricsSource.value = ''
    void fetchLyrics(songId)
  },
  { immediate: true }
)

const retryLyrics = () => {
  if (songDetail.value?.songId) void fetchLyrics(songDetail.value.songId)
}

watch(activeLyricIndex, async index => {
  if (index < 0 || !lyricsContainer.value) return
  await nextTick()
  const container = lyricsContainer.value
  const activeLine = container.querySelector<HTMLElement>('[data-active="true"]')
  if (!activeLine) return

  // scrollIntoView also scrolls outer ancestors (including the drawer body),
  // which can move the playback controls out of view while lyrics advance.
  // Adjust only the lyrics viewport so the fixed player layout stays put.
  const containerRect = container.getBoundingClientRect()
  const lineRect = activeLine.getBoundingClientRect()
  const lineTop = container.scrollTop + lineRect.top - containerRect.top
  const targetTop = lineTop - (container.clientHeight - lineRect.height) / 2

  container.scrollTo({ top: Math.max(0, targetTop), behavior: 'smooth' })
})

// 对评论进行排序，最新的显示在前面
const comments = computed(() => {
  if (!songDetail.value?.comments) return []
  return [...songDetail.value.comments].sort((a, b) => b.commentId - a.commentId)
})

// 发布评论
const handleComment = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  if (!commentContent.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  
  try {
    const songId = songDetail.value?.songId
    if (!songId) return
    
    const content = commentContent.value.trim()
    const res = await addSongComment({
      songId,
      content
    })
    
    if (res.code === 0) {
      ElMessage.success('评论发布成功')
      commentContent.value = ''
      // 重新获取歌曲详情以更新评论列表
      const detailRes = await getSongDetail(songId)
      if (detailRes.code === 0 && detailRes.data) {
        songDetail.value = detailRes.data as unknown as SongDetail
      }
    } else {
      ElMessage.error('评论发布失败')
    }
  } catch (error) {
    ElMessage.error('评论发布失败')
  }
}

const formatDate = (date: string) => {
  return new Date(date).toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric'
  })
}

// 处理点赞
const handleLike = async (comment: any) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const actingUserId = userStore.userInfo.userId
    const nextLiked = !comment.liked
    const res = nextLiked
      ? await likeComment(comment.commentId)
      : await cancelLikeComment(comment.commentId)
    if (userStore.userInfo.userId !== actingUserId) return

    if (res.code === 0) {
      if (songDetail.value && songDetail.value.comments) {
        const updatedComments = songDetail.value.comments.map(item => {
          if (item.commentId === comment.commentId) {
            return {
              ...item,
              likeCount: Number(res.data ?? Math.max(0, item.likeCount + (nextLiked ? 1 : -1))),
              liked: nextLiked
            }
          }
          return item
        })
        
        songDetail.value = {
          ...songDetail.value,
          comments: updatedComments
        }
      }

      ElMessage.success(nextLiked ? '点赞成功' : '已取消点赞')
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('点赞失败')
  }
}

// 删除评论
const handleDelete = async (comment: any) => {
  try {
    const res = await deleteComment(comment.commentId)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      // 重新获取歌曲详情以更新评论列表
      const songId = songDetail.value?.songId
      if (songId) {
        const detailRes = await getSongDetail(songId)
        if (detailRes.code === 0 && detailRes.data) {
          songDetail.value = detailRes.data as unknown as SongDetail
        }
      }
    } else {
      ElMessage.error('删除失败')
    }
  } catch (error) {
    ElMessage.error('删除失败')
  }
}
</script>

<template>
  <div class="h-full p-6 overflow-hidden mr-16">
    <div v-if="songDetail" class="flex h-full min-h-0 flex-col gap-6">
      <!-- 歌曲信息 -->
      <div class="space-y-2">
        <div class="flex items-center justify-between gap-3">
        <h3 class="text-xl font-semibold text-primary-foreground">歌曲信息</h3>
          <el-button size="small" :loading="downloading" @click="handleDownload">
            <icon-material-symbols:download class="mr-1 text-base" />
            下载歌曲
          </el-button>
        </div>
        <div class="grid grid-cols-2 gap-4 text-sm text-muted-foreground">
          <div>
            <span class="text-primary-foreground">专辑：</span>
            {{ songDetail.album }}
          </div>
          <div>
            <span class="text-primary-foreground">发行时间：</span>
            {{ formatDate(songDetail.releaseTime) }}
          </div>
        </div>
      </div>

      <div class="inline-flex h-10 items-center gap-1 rounded-lg bg-muted/70 p-1 text-muted-foreground">
        <button
          v-for="tab in [{ label: '歌词', value: 'lyrics' }, { label: '评论', value: 'comments' }]"
          :key="tab.value"
          class="rounded-md px-4 py-1.5 text-sm font-medium transition-colors"
          :class="activeTab === tab.value ? 'bg-background text-foreground shadow-sm' : 'hover:text-foreground'"
          @click="activeTab = tab.value as 'lyrics' | 'comments'"
        >
          {{ tab.label }}
          <span v-if="tab.value === 'comments'" class="ml-1 text-xs">{{ songDetail.comments?.length || 0 }}</span>
        </button>
      </div>

      <!-- 歌词区 -->
      <section v-if="activeTab === 'lyrics'" class="min-h-0 flex-1 overflow-y-auto px-2" ref="lyricsContainer">
        <div v-if="lyricsLoading" class="flex h-full items-center justify-center text-muted-foreground">
          正在获取歌词…
        </div>
        <el-empty v-else-if="lyricsError" :description="lyricsError">
          <el-button v-if="lyricsCanRetry" text type="primary" @click="retryLyrics">重试</el-button>
        </el-empty>
        <div v-else-if="timedLyricLines.length" class="space-y-5 py-8 text-center">
          <button
            v-for="(line, index) in timedLyricLines"
            :key="`${line.time}-${index}`"
            type="button"
            :data-active="index === activeLyricIndex"
            class="group relative w-full rounded-md px-10 py-1 text-center text-base leading-relaxed transition-all duration-300 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
            :aria-label="`从这句开始播放：${line.text}`"
            title="从这句开始播放"
            :class="[
              hasSyncedLyrics && index === activeLyricIndex
                ? 'scale-105 font-semibold text-primary'
                : 'text-muted-foreground hover:text-foreground',
              hasSyncedLyrics && index === activeLyricIndex + 1 ? 'opacity-80' : '',
            ]"
            @click="playLyricLine(index)"
          >
            <span class="whitespace-pre-wrap">{{ line.text }}</span>
            <Icon
              icon="material-symbols:play-arrow-rounded"
              class="absolute right-2 top-1/2 h-5 w-5 -translate-y-1/2 text-primary opacity-60 transition-opacity md:opacity-0 md:group-hover:opacity-100 md:group-focus-visible:opacity-100"
              aria-hidden="true"
            />
          </button>
        </div>
        <div v-else-if="plainLyricLines.length" class="space-y-4 py-8 text-center">
          <p v-for="(line, index) in plainLyricLines" :key="index" class="whitespace-pre-wrap text-base leading-relaxed text-muted-foreground">
            {{ line.text }}
          </p>
        </div>
        <el-empty v-else description="暂未找到这首歌曲的歌词" />
        <p v-if="lyricsSource" class="py-3 text-center text-xs text-muted-foreground">歌词来源：{{ lyricsSource }}</p>
      </section>

      <!-- 评论区 -->
      <div v-else class="min-h-0 flex-1 space-y-4 overflow-y-auto pr-2">
        <h3 class="text-xl font-semibold text-primary-foreground">评论（{{ formatNumber(songDetail.comments?.length || 0) }}）</h3>
        
        <!-- 评论输入框 -->
        <div class="mb-4">
          <div class="flex items-start gap-3">
            <div class="flex-1">
              <el-input
                v-model="commentContent"
                type="textarea"
                :rows="4"
                :maxlength="maxLength"
                placeholder="说点什么吧"
                resize="none"
                show-word-limit
              />
              <div class="flex justify-end items-center mt-4">
                <button @click="handleComment" :disabled="!commentContent.trim()"
                  class="px-6 py-1.5 bg-primary text-white rounded-full text-sm disabled:opacity-50 disabled:cursor-not-allowed hover:bg-primary/90 transition-colors">
                  发布
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 评论列表 -->
        <div v-if="comments.length > 0" class="space-y-4">
          <template v-for="comment in comments" :key="comment.commentId">
            <div class="flex gap-3 group">
              <div class="w-10 h-10 rounded-full overflow-hidden flex-shrink-0 mt-0.5">
                <img :src="comment.userAvatar || coverImg" alt="avatar" class="w-full h-full object-cover" />
              </div>
              <div class="flex-1">
                <div class="flex items-center gap-2">
                  <span class="text-sm font-medium text-primary">{{ comment.username }}</span>
                </div>
                <p class="text-sm mt-1 mb-2">{{ comment.content }}</p>
                <div class="flex items-center justify-between text-sm text-gray-400">
                  <span class="text-xs">{{ comment.createTime }}</span>
                  <div class="flex items-center gap-4">
                    <!-- 如果是用户自己的评论，显示删除按钮 -->
                    <button v-if="comment.username === currentUsername"
                      class="flex items-center gap-1 hover:text-red-500 opacity-0 group-hover:opacity-100 transition-opacity"
                      @click="handleDelete(comment)"
                    >
                      <icon-material-symbols:delete-outline />
                      <span>删除</span>
                    </button>
                    <button 
                      class="flex items-center gap-1 hover:text-red-500 transition-colors"
                      :class="comment.liked ? 'text-red-500' : 'text-gray-400'"
                      :aria-pressed="Boolean(comment.liked)"
                      :title="comment.liked ? '取消点赞' : '点赞评论'"
                      @click="handleLike(comment)"
                    >
                      <span>{{ formatNumber(comment.likeCount) }}</span>
                      <icon-material-symbols:thumb-up v-if="comment.liked" />
                      <icon-material-symbols:thumb-up-outline v-else />
                    </button>
                  </div>
                </div>
              </div>
            </div>
            <div class="border-b border-gray-300/70"></div>
          </template>
        </div>
        <div v-else class="text-center py-8 text-gray-500">
          <p>暂无评论，快来抢沙发吧~</p>
        </div>
      </div>
    </div>
    <div v-else class="flex items-center justify-center h-full">
      <el-empty description="暂无歌曲信息" />
    </div>
  </div>
</template>

<style scoped>
.el-button {
  --el-button-hover-text-color: var(--el-color-primary);
  --el-button-hover-bg-color: transparent;
}

:deep(.el-input__wrapper) {
  border-radius: 8px;
}

:deep(.el-textarea__inner) {
  border-radius: 12px !important;
}
</style>
