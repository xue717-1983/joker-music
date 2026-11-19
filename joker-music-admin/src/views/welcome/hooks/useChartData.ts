import {
  getAllUsersCount,
  getAllArtistsCount,
  getAllSongsCount,
  getAllPlaylistsCount
} from "@/api/data";
import { onMounted, ref, type Ref } from "vue";

export default () => {
  /** Headline totals must remain independent from optional breakdown-chart requests. */
  const userCount = ref<number>(0);
  const artistCount = ref<number>(0);
  const songCount = ref<number>(0);
  const playlistCount = ref<number>(0);
  const headlineLoading = ref(true);
  const headlineError = ref("");

  /** Song-style breakdown */
  const westernPopCount = ref<number>(0);
  const chinesePopCount = ref<number>(0);
  const cantonesePopCount = ref<number>(0);
  const koreanPopCount = ref<number>(0);
  const classicCount = ref<number>(0);
  const hiphopCount = ref<number>(0);
  const rockCount = ref<number>(0);
  const electronicCount = ref<number>(0);
  const jazzCount = ref<number>(0);
  const lightCount = ref<number>(0);

  /** Artist-area breakdown */
  const countAmerica = ref<number>(0);
  const countChina = ref<number>(0);
  const countKorea = ref<number>(0);
  const countJapan = ref<number>(0);
  const countGermany = ref<number>(0);
  const countBritain = ref<number>(0);

  /** Artist-gender breakdown */
  const maleCount = ref<number>(0);
  const femaleCount = ref<number>(0);

  const songTypes = [
    "欧美流行",
    "华语流行",
    "粤语流行",
    "韩国流行",
    "古典",
    "嘻哈说唱",
    "摇滚",
    "电子",
    "节奏布鲁斯",
    "轻音乐"
  ];
  const artistAreas = ["美国", "中国", "韩国", "日本", "德国", "英国"];
  const artistGenders = [0, 1];

  const songTypeCounts = [
    westernPopCount,
    chinesePopCount,
    cantonesePopCount,
    koreanPopCount,
    classicCount,
    hiphopCount,
    rockCount,
    electronicCount,
    jazzCount,
    lightCount
  ];
  const artistAreaCounts = [
    countAmerica,
    countChina,
    countKorea,
    countJapan,
    countGermany,
    countBritain
  ];
  const artistGenderCounts = [maleCount, femaleCount];

  const readCount = async (
    label: string,
    request: () => Promise<any>,
    target: Ref<number>
  ): Promise<boolean> => {
    try {
      const response = await request();
      const count = Number(response?.data);
      if (response?.code !== 0 || !Number.isFinite(count)) {
        throw new Error(response?.message || "统计接口返回了无效数据");
      }
      target.value = count;
      return true;
    } catch (error) {
      console.error(`获取${label}失败:`, error);
      return false;
    }
  };

  const fetchData = async () => {
    headlineLoading.value = true;
    headlineError.value = "";
    const headlineResults = await Promise.all([
      readCount("用户总数", getAllUsersCount, userCount),
      readCount("歌手总数", getAllArtistsCount, artistCount),
      readCount("歌曲总数", getAllSongsCount, songCount),
      readCount("歌单总数", getAllPlaylistsCount, playlistCount)
    ]);
    headlineLoading.value = false;

    if (headlineResults.some(success => !success)) {
      headlineError.value = "部分总量统计暂时无法加载，请检查登录状态或网络连接。";
    }

    // Each breakdown is isolated: a failure here never clears the headline totals.
    const breakdownRequests = [
      ...songTypes.map((type, index) =>
        readCount(`歌曲类型「${type}」`, () => getAllSongsCount(type), songTypeCounts[index])
      ),
      ...artistAreas.map((area, index) =>
        readCount(`歌手地区「${area}」`, () => getAllArtistsCount(undefined, area), artistAreaCounts[index])
      ),
      ...artistGenders.map((gender, index) =>
        readCount(`歌手性别「${gender}」`, () => getAllArtistsCount(gender), artistGenderCounts[index])
      )
    ];
    void Promise.allSettled(breakdownRequests);
  };

  onMounted(() => void fetchData());

  return {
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
    femaleCount,
    refreshCounts: fetchData
  };
};
