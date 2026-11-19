package cn.edu.seig.jokermusic.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class DashboardTrendVO {

    private Integer days;
    private String granularity;
    private List<String> labels;
    private List<Long> userRegistrations;
    private List<Long> feedbackSubmissions;
}
