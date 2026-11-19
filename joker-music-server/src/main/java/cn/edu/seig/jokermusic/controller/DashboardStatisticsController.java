package cn.edu.seig.jokermusic.controller;

import cn.edu.seig.jokermusic.model.vo.DashboardTrendVO;
import cn.edu.seig.jokermusic.result.Result;
import cn.edu.seig.jokermusic.service.DashboardStatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/dashboard")
public class DashboardStatisticsController {

    private final DashboardStatisticsService dashboardStatisticsService;

    public DashboardStatisticsController(DashboardStatisticsService dashboardStatisticsService) {
        this.dashboardStatisticsService = dashboardStatisticsService;
    }

    @GetMapping("/trends")
    public Result<DashboardTrendVO> getTrends(@RequestParam(required = false) Integer days) {
        return dashboardStatisticsService.getTrends(days);
    }
}
