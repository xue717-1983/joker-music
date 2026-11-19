<script setup lang="ts">
import { ref } from "vue";
import ReCol from "@/components/ReCol";
import { useDark } from "./utils";
import { ReNormalCountTo } from "@/components/ReCountTo";
import { ChartBar, ChartPie1, ChartPie2, ChartTrend } from "./components/charts";
import useChartData from "./hooks/useChartData";
import useDashboardTrends from "./hooks/useDashboardTrends";
import GroupLine from "@iconify-icons/ri/group-line";
import Artist from "@iconify-icons/ri/mic-fill";
import Music from "@iconify-icons/ri/music-2-fill";
import Album from "@iconify-icons/ri/album-fill";

defineOptions({
  name: "Welcome"
});

const { isDark } = useDark();
const { selectedDays, loading: trendLoading, error: trendError, trendData } = useDashboardTrends();

const {
  userCount,
  artistCount,
  songCount,
  playlistCount,
  headlineLoading,
  headlineError,
  westernPopCount,
  chinesePopCount,
  cantonesePopCount,
  koreanPopCount,
  classicCount,
  hiphopCount,
  rockCount,
  electronicCount,
  jazzCount,
  lightCount,
  countAmerica,
  countChina,
  countKorea,
  countJapan,
  countGermany,
  countBritain,
  maleCount,
  femaleCount
} = useChartData();

const pieChartData1 = ref([
  { value: westernPopCount, name: "欧美流行" },
  { value: chinesePopCount, name: "华语流行" },
  { value: cantonesePopCount, name: "粤语流行" },
  { value: koreanPopCount, name: "韩国流行" },
  { value: classicCount, name: "古典" },
  { value: hiphopCount, name: "嘻哈说唱" },
  { value: rockCount, name: "摇滚" },
  { value: electronicCount, name: "电子" },
  { value: jazzCount, name: "节奏布鲁斯" },
  { value: lightCount, name: "轻音乐" }
]);

const pieChartData2 = ref([
  { value: maleCount, name: "男" },
  { value: femaleCount, name: "女" }
]);
</script>

<template>
  <div>
    <el-alert
      v-if="headlineError"
      class="mb-4"
      :title="headlineError"
      type="warning"
      :closable="false"
      show-icon
    />
    <el-row v-loading="headlineLoading" :gutter="24" justify="space-around">
      <re-col
        v-motion
        class="mb-[18px]"
        :value="6"
        :md="12"
        :sm="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 80 * 1
          }
        }"
      >
        <el-card class="line-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">
              {{ "用户数量" }}
            </span>
            <div
              class="w-8 h-8 flex justify-center items-center rounded-md"
              :style="{
                backgroundColor: isDark ? 'transparent' : '#fff0f2'
              }"
            >
              <IconifyIconOffline
                :icon="GroupLine"
                :color="'#e60026'"
                width="18"
              />
            </div>
          </div>
          <div class="mt-3">
            <div class="w-full">
              <ReNormalCountTo
                :duration="2200"
                :fontSize="'2.5em'"
                :startVal="0"
                :endVal="userCount"
              />
            </div>
          </div>
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="6"
        :md="12"
        :sm="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 80 * 2
          }
        }"
      >
        <el-card class="line-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">
              {{ "歌手数量" }}
            </span>
            <div
              class="w-8 h-8 flex justify-center items-center rounded-md"
              :style="{
                backgroundColor: isDark ? 'transparent' : '#f3f3f3'
              }"
            >
              <IconifyIconOffline
                :icon="Artist"
                :color="'#454545'"
                width="18"
              />
            </div>
          </div>
          <div class="mt-3">
            <div class="w-full">
              <ReNormalCountTo
                :duration="2200"
                :fontSize="'2.5em'"
                :startVal="0"
                :endVal="artistCount"
              />
            </div>
          </div>
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="6"
        :md="12"
        :sm="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 80 * 3
          }
        }"
      >
        <el-card class="line-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">
              {{ "歌曲数量" }}
            </span>
            <div
              class="w-8 h-8 flex justify-center items-center rounded-md"
              :style="{
                backgroundColor: isDark ? 'transparent' : '#fff0f2'
              }"
            >
              <IconifyIconOffline :icon="Music" :color="'#b4001e'" width="18" />
            </div>
          </div>
          <div class="mt-3">
            <div class="w-full">
              <ReNormalCountTo
                :duration="2200"
                :fontSize="'2.5em'"
                :startVal="0"
                :endVal="songCount"
              />
            </div>
          </div>
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="6"
        :md="12"
        :sm="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 80 * 4
          }
        }"
      >
        <el-card class="line-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">
              {{ "歌单数量" }}
            </span>
            <div
              class="w-8 h-8 flex justify-center items-center rounded-md"
              :style="{
                backgroundColor: isDark ? 'transparent' : '#f3f3f3'
              }"
            >
              <IconifyIconOffline :icon="Album" :color="'#777777'" width="18" />
            </div>
          </div>
          <div class="mt-3">
            <div class="w-full">
              <ReNormalCountTo
                :duration="2200"
                :fontSize="'2.5em'"
                :startVal="0"
                :endVal="playlistCount"
              />
            </div>
          </div>
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="24"
        :xs="24"
        :initial="{ opacity: 0, y: 50 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 320 } }"
      >
        <el-card class="trend-card" shadow="never">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 class="text-base font-semibold">业务趋势</h2>
              <p class="mt-1 text-xs text-[var(--el-text-color-secondary)]">用户注册与反馈提交量</p>
            </div>
            <el-radio-group v-model="selectedDays" size="small" aria-label="趋势时间范围">
              <el-radio-button :value="30">近 30 天</el-radio-button>
              <el-radio-button :value="90">近 90 天</el-radio-button>
              <el-radio-button :value="365">近 12 个月</el-radio-button>
            </el-radio-group>
          </div>
          <el-alert
            v-if="trendError"
            class="mt-4"
            :title="trendError"
            type="error"
            :closable="false"
            show-icon
          />
          <ChartTrend v-else class="mt-3" :trend-data="trendData" :loading="trendLoading" />
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 400
          }
        }"
      >
        <el-card class="bar-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">歌曲类型比例</span>
          </div>
          <div class="flex justify-between items-start mt-3">
            <ChartPie1 :chartData="pieChartData1" />
          </div>
        </el-card>
      </re-col>

      <re-col
        v-motion
        class="mb-[18px]"
        :value="12"
        :xs="24"
        :initial="{
          opacity: 0,
          y: 100
        }"
        :enter="{
          opacity: 1,
          y: 0,
          transition: {
            delay: 400
          }
        }"
      >
        <el-card class="bar-card" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">歌手国籍分布</span>
          </div>
          <div class="flex justify-between items-start mt-3">
            <ChartBar
              :barChartData="[
                countAmerica,
                countChina,
                countKorea,
                countJapan,
                countGermany,
                countBritain
              ]"
            />
          </div>
        </el-card>

        <el-card class="bar-card bar-position" shadow="never">
          <div class="flex justify-between">
            <span class="text-md font-medium">歌手性别比例</span>
          </div>
          <div class="flex justify-between items-start mt-3">
            <ChartPie2 :chartData="pieChartData2" />
          </div>
        </el-card>
      </re-col>
    </el-row>
  </div>
</template>

<style lang="scss" scoped>
:deep(.el-card) {
  --el-card-border-color: none;

  /* 解决概率进度条宽度 */
  .el-progress--line {
    width: 85%;
  }

  /* 解决概率进度条字体大小 */
  .el-progress-bar__innerText {
    font-size: 15px;
  }

  /* 隐藏 el-scrollbar 滚动条 */
  .el-scrollbar__bar {
    display: none;
  }

  /* el-timeline 每一项上下、左右边距 */
  .el-timeline-item {
    margin: 0 6px;
  }
}

.main-content {
  margin: 20px 20px 0 !important;
}

.bar-position {
  margin-top: 18px;
}
</style>
