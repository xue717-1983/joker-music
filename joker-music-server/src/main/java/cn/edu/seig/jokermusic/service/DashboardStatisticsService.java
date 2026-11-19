package cn.edu.seig.jokermusic.service;

import cn.edu.seig.jokermusic.mapper.DashboardStatisticsMapper;
import cn.edu.seig.jokermusic.model.vo.DailyCountVO;
import cn.edu.seig.jokermusic.model.vo.DashboardTrendVO;
import cn.edu.seig.jokermusic.result.Result;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardStatisticsService {

    private static final List<Integer> SUPPORTED_RANGES = List.of(30, 90, 365);
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("yyyy-MM");

    private final DashboardStatisticsMapper statisticsMapper;

    public DashboardStatisticsService(DashboardStatisticsMapper statisticsMapper) {
        this.statisticsMapper = statisticsMapper;
    }

    public Result<DashboardTrendVO> getTrends(Integer requestedDays) {
        int days = requestedDays == null ? 365 : requestedDays;
        if (!SUPPORTED_RANGES.contains(days)) {
            return Result.error("趋势范围仅支持 30、90 或 365 天");
        }

        LocalDate today = LocalDate.now();
        boolean monthly = days == 365;
        LocalDate startDate = monthly
                ? YearMonth.from(today).minusMonths(11).atDay(1)
                : today.minusDays(days - 1L);
        LocalDate endDateExclusive = monthly
                ? YearMonth.from(today).plusMonths(1).atDay(1)
                : today.plusDays(1);
        Function<LocalDate, String> periodKey = monthly
                ? date -> YearMonth.from(date).toString()
                : LocalDate::toString;

        Map<String, Long> userCounts = aggregate(
                statisticsMapper.countUserRegistrations(startDate, endDateExclusive), periodKey);
        Map<String, Long> feedbackCounts = aggregate(
                statisticsMapper.countFeedbackSubmissions(startDate, endDateExclusive), periodKey);

        List<String> labels = new ArrayList<>();
        List<Long> userRegistrations = new ArrayList<>();
        List<Long> feedbackSubmissions = new ArrayList<>();
        if (monthly) {
            YearMonth firstMonth = YearMonth.from(today).minusMonths(11);
            for (int index = 0; index < 12; index++) {
                YearMonth month = firstMonth.plusMonths(index);
                appendPoint(month.toString(), month.format(MONTH_LABEL), userCounts, feedbackCounts,
                        labels, userRegistrations, feedbackSubmissions);
            }
        } else {
            for (int index = 0; index < days; index++) {
                LocalDate date = startDate.plusDays(index);
                appendPoint(date.toString(), date.format(DAY_LABEL), userCounts, feedbackCounts,
                        labels, userRegistrations, feedbackSubmissions);
            }
        }

        DashboardTrendVO trend = new DashboardTrendVO();
        trend.setDays(days);
        trend.setGranularity(monthly ? "month" : "day");
        trend.setLabels(labels);
        trend.setUserRegistrations(userRegistrations);
        trend.setFeedbackSubmissions(feedbackSubmissions);
        return Result.success(trend);
    }

    private Map<String, Long> aggregate(List<DailyCountVO> rows, Function<LocalDate, String> keyFunction) {
        return rows.stream().collect(Collectors.toMap(
                row -> keyFunction.apply(row.getTrendDate()),
                row -> row.getTotal() == null ? 0L : row.getTotal(),
                Long::sum,
                HashMap::new));
    }

    private void appendPoint(String key,
                             String label,
                             Map<String, Long> userCounts,
                             Map<String, Long> feedbackCounts,
                             List<String> labels,
                             List<Long> userRegistrations,
                             List<Long> feedbackSubmissions) {
        labels.add(label);
        userRegistrations.add(userCounts.getOrDefault(key, 0L));
        feedbackSubmissions.add(feedbackCounts.getOrDefault(key, 0L));
    }
}
