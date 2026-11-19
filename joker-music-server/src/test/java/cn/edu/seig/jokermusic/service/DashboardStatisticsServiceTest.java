package cn.edu.seig.jokermusic.service;

import cn.edu.seig.jokermusic.mapper.DashboardStatisticsMapper;
import cn.edu.seig.jokermusic.model.vo.DailyCountVO;
import cn.edu.seig.jokermusic.result.Result;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardStatisticsServiceTest {

    @Test
    void fillsMissingDaysForDailyTrend() {
        DashboardStatisticsMapper mapper = mock(DashboardStatisticsMapper.class);
        DashboardStatisticsService service = new DashboardStatisticsService(mapper);
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(29);
        when(mapper.countUserRegistrations(start, today.plusDays(1)))
                .thenReturn(List.of(row(today, 2), row(today.minusDays(2), 3)));
        when(mapper.countFeedbackSubmissions(start, today.plusDays(1)))
                .thenReturn(List.of(row(today.minusDays(2), 1)));

        Result<?> response = service.getTrends(30);
        var data = (cn.edu.seig.jokermusic.model.vo.DashboardTrendVO) response.getData();

        assertEquals(0, response.getCode());
        assertEquals(30, data.getLabels().size());
        assertEquals("day", data.getGranularity());
        assertEquals(3L, data.getUserRegistrations().get(27));
        assertEquals(1L, data.getFeedbackSubmissions().get(27));
        assertEquals(0L, data.getUserRegistrations().get(28));
        assertEquals(2L, data.getUserRegistrations().get(29));
    }

    @Test
    void aggregatesDailyRowsIntoTwelveCalendarMonths() {
        DashboardStatisticsMapper mapper = mock(DashboardStatisticsMapper.class);
        DashboardStatisticsService service = new DashboardStatisticsService(mapper);
        YearMonth firstMonth = YearMonth.from(LocalDate.now()).minusMonths(11);
        LocalDate start = firstMonth.atDay(1);
        LocalDate endExclusive = YearMonth.from(LocalDate.now()).plusMonths(1).atDay(1);
        LocalDate firstDay = firstMonth.atDay(3);
        LocalDate secondDay = firstMonth.atDay(18);
        when(mapper.countUserRegistrations(start, endExclusive))
                .thenReturn(List.of(row(firstDay, 4), row(secondDay, 2)));
        when(mapper.countFeedbackSubmissions(start, endExclusive))
                .thenReturn(List.of(row(secondDay, 3)));

        Result<?> response = service.getTrends(365);
        var data = (cn.edu.seig.jokermusic.model.vo.DashboardTrendVO) response.getData();

        assertEquals(0, response.getCode());
        assertEquals(12, data.getLabels().size());
        assertEquals("month", data.getGranularity());
        assertEquals(6L, data.getUserRegistrations().get(0));
        assertEquals(3L, data.getFeedbackSubmissions().get(0));
    }

    @Test
    void rejectsUnsupportedDateRanges() {
        DashboardStatisticsMapper mapper = mock(DashboardStatisticsMapper.class);
        DashboardStatisticsService service = new DashboardStatisticsService(mapper);

        Result<?> response = service.getTrends(45);

        assertEquals(1, response.getCode());
        verify(mapper, never()).countUserRegistrations(any(), any());
        verify(mapper, never()).countFeedbackSubmissions(any(), any());
    }

    private DailyCountVO row(LocalDate date, long count) {
        DailyCountVO row = new DailyCountVO();
        row.setTrendDate(date);
        row.setTotal(count);
        return row;
    }
}
