<script setup lang="ts">
import { computed, nextTick, ref, watch } from "vue";
import { useDark, useECharts } from "@pureadmin/utils";
import type { DashboardTrendData } from "@/api/data";

const props = defineProps<{
  trendData: DashboardTrendData;
  loading: boolean;
}>();

const { isDark } = useDark();
const theme = computed(() => (isDark.value ? "dark" : "light"));
const chartRef = ref<HTMLDivElement>();
const { setOptions } = useECharts(chartRef, { theme });

watch(
  () => [props.trendData, isDark.value],
  async () => {
    await nextTick();
    setOptions({
      color: ["#e60026", "#159a8c"],
      tooltip: {
        trigger: "axis",
        axisPointer: { type: "line" }
      },
      legend: {
        top: 0,
        right: 8,
        itemWidth: 10,
        itemHeight: 10,
        textStyle: { color: isDark.value ? "#cbd5e1" : "#606266" }
      },
      grid: { top: 42, left: 18, right: 20, bottom: 12, containLabel: true },
      xAxis: {
        type: "category",
        boundaryGap: false,
        data: props.trendData.labels,
        axisLabel: {
          color: isDark.value ? "#a6adbb" : "#909399",
          hideOverlap: true
        },
        axisLine: { lineStyle: { color: isDark.value ? "#41444b" : "#e4e7ed" } }
      },
      yAxis: {
        type: "value",
        minInterval: 1,
        axisLabel: { color: isDark.value ? "#a6adbb" : "#909399" },
        splitLine: { lineStyle: { color: isDark.value ? "#343841" : "#ebeef5" } }
      },
      series: [
        {
          name: "用户注册",
          type: "line",
          smooth: true,
          showSymbol: false,
          emphasis: { focus: "series" },
          areaStyle: { opacity: 0.08 },
          data: props.trendData.userRegistrations
        },
        {
          name: "反馈提交",
          type: "line",
          smooth: true,
          showSymbol: false,
          emphasis: { focus: "series" },
          data: props.trendData.feedbackSubmissions
        }
      ]
    });
  },
  { deep: true, immediate: true }
);
</script>

<template>
  <div v-loading="loading" ref="chartRef" class="h-[320px] w-full" />
</template>
