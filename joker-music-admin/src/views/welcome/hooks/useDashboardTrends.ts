import { onMounted, ref, watch } from "vue";
import { getDashboardTrends, type DashboardTrendData } from "@/api/data";

export default () => {
  const selectedDays = ref(365);
  const loading = ref(false);
  const error = ref("");
  const trendData = ref<DashboardTrendData>({
    days: 365,
    granularity: "month",
    labels: [],
    userRegistrations: [],
    feedbackSubmissions: []
  });
  let requestId = 0;

  const fetchTrends = async (days: number) => {
    const currentRequestId = ++requestId;
    loading.value = true;
    error.value = "";

    try {
      const response = await getDashboardTrends(days);
      if (currentRequestId !== requestId) return;
      if (response.code !== 0 || !response.data || typeof response.data !== "object") {
        throw new Error(response.message || "获取趋势数据失败");
      }
      trendData.value = response.data as DashboardTrendData;
    } catch (requestError) {
      if (currentRequestId !== requestId) return;
      error.value = requestError instanceof Error ? requestError.message : "获取趋势数据失败";
    } finally {
      if (currentRequestId === requestId) loading.value = false;
    }
  };

  watch(selectedDays, days => void fetchTrends(days));
  onMounted(() => void fetchTrends(selectedDays.value));

  return { selectedDays, loading, error, trendData, refreshTrends: fetchTrends };
};
