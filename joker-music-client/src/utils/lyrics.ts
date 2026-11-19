import type { LyricLine } from '@/api/interface'

const LRC_TIMESTAMP = /\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\]/g

/** Parse synchronized LRC lines and also retain plain, untimed lyric lines. */
export const parseLyrics = (rawLyrics: string): LyricLine[] => {
  const lines: LyricLine[] = []

  rawLyrics.split(/\r?\n/).forEach(rawLine => {
    const timestamps = [...rawLine.matchAll(LRC_TIMESTAMP)]
    const text = rawLine
      .replace(LRC_TIMESTAMP, '')
      .replace(/<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>/g, '')
      .trim()
    if (!text) return

    // Skip LRC metadata, but keep normal lines that do not have a timestamp.
    if (!timestamps.length && /^\[(?:ar|al|ti|by|re|ve|offset):.*\]$/i.test(text)) return
    if (!timestamps.length) {
      lines.push({ time: null, text })
      return
    }

    timestamps.forEach(timestamp => {
      const minutes = Number(timestamp[1])
      const seconds = Number(timestamp[2])
      const fraction = timestamp[3] || '0'
      const milliseconds = Number(fraction.padEnd(3, '0').slice(0, 3))
      lines.push({
        time: minutes * 60 + seconds + milliseconds / 1000,
        text,
      })
    })
  })

  return lines.sort((left, right) => left.time - right.time)
}

export const isSyncedLyrics = (rawLyrics: string) =>
  /\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?\]/.test(rawLyrics)

export const getCurrentLyricIndex = (lines: LyricLine[], currentTime: number) => {
  let low = 0
  let high = lines.length - 1
  let activeIndex = -1

  while (low <= high) {
    const middle = Math.floor((low + high) / 2)
    const time = lines[middle].time
    if (time !== null && time <= currentTime) {
      activeIndex = middle
      low = middle + 1
    } else {
      high = middle - 1
    }
  }

  return activeIndex
}
