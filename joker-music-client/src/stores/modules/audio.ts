import { defineStore } from 'pinia'
import piniaPersistConfig from '@/stores/helper/persist'
import { trackListData } from '@/mock'
import { AudioState, trackModel } from '@/stores/interface'
import { Song } from '@/api/interface'
/**
 * 音频
 */
export const AudioStore = defineStore({
  id: 'AudioStore',
  state: (): AudioState => ({
    // 歌曲缓存
    trackList: trackListData,
    // 当前播放歌曲索引
    currentSongIndex: 0,
    // 音量
    volume: 50,
    // 音质
    quality: 'exhigh',
    currentPageSongs: [], // 当前页面的歌曲列表
  }),
  actions: {
    //set AudioStore
    setAudioStore<T extends keyof AudioState>(key: T, value: AudioState[T]) {
      this[key] = value
    },
    // 新增歌曲或歌曲数组到 trackList
    addTracks(newTracks: trackModel | trackModel[]) {
      const tracksToAdd = Array.isArray(newTracks) ? newTracks : [newTracks]
      for (const track of tracksToAdd) {
        const existingIndex = this.trackList.findIndex(existingTrack => existingTrack.id === track.id)
        if (existingIndex >= 0) {
          this.currentSongIndex = existingIndex
        } else {
          this.trackList.push(track)
          this.currentSongIndex = this.trackList.length - 1
        }
      }
    },
    enqueueTrack(track: trackModel) {
      if (this.trackList.some(existingTrack => existingTrack.id === track.id)) return false

      this.trackList.push(track)
      if (this.trackList.length === 1) this.currentSongIndex = 0
      return true
    },
    moveTrack(fromIndex: number, toIndex: number) {
      if (
        fromIndex < 0 ||
        toIndex < 0 ||
        fromIndex >= this.trackList.length ||
        toIndex >= this.trackList.length ||
        fromIndex === toIndex
      ) return

      const currentTrackId = this.trackList[this.currentSongIndex]?.id
      const [track] = this.trackList.splice(fromIndex, 1)
      this.trackList.splice(toIndex, 0, track)

      if (currentTrackId) {
        this.currentSongIndex = this.trackList.findIndex(item => item.id === currentTrackId)
      }
    },
    // 删除指定歌曲
    deleteTrack(id: number | string) {
      const removedIndex = this.trackList.findIndex(track => track.id === String(id))
      if (removedIndex < 0) return

      this.trackList.splice(removedIndex, 1)
      if (this.trackList.length === 0) {
        this.currentSongIndex = 0
      } else if (removedIndex < this.currentSongIndex) {
        this.currentSongIndex--
      } else if (this.currentSongIndex >= this.trackList.length) {
        this.currentSongIndex = this.trackList.length - 1
      }
    },
    clearTracks() {
      this.trackList = []
      this.currentSongIndex = 0
    },
    // 设置当前页面的歌曲列表
    setCurrentPageSongs(songs: Song[]) {
      this.currentPageSongs = songs
    }
  },
  persist: piniaPersistConfig('AudioStore'),
})
